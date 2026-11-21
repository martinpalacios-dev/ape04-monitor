package ec.edu.uta.monitor_balancer_service.service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import ec.edu.uta.monitor_balancer_service.client.ClienteHttpSalud;
import ec.edu.uta.monitor_balancer_service.config.MonitorProperties;
import ec.edu.uta.monitor_balancer_service.config.MonitorProperties.Instancia;
import ec.edu.uta.monitor_balancer_service.config.MonitorProperties.Servicio;
import ec.edu.uta.monitor_balancer_service.dto.EstadoResponse;
import ec.edu.uta.monitor_balancer_service.dto.InstanciaResponse;
import ec.edu.uta.monitor_balancer_service.dto.InstanciaResumen;
import ec.edu.uta.monitor_balancer_service.dto.ServicioResponse;
import ec.edu.uta.monitor_balancer_service.model.Observacion;
import jakarta.annotation.PreDestroy;

/**
 * Verifica periodicamente NGINX y las instancias, guarda la ultima observacion
 * de cada destino y calcula el estado global. Los endpoints leen estos datos
 * en memoria: nunca se bloquean esperando a un backend caido.
 */
@Service
public class SaludService {

    private static final String NGINX = "NGINX";
    private static final int MAX_HISTORIAL = 200;

    private final MonitorProperties props;
    private final ClienteHttpSalud cliente;
    private final AlertaService alertas;

    private final ExecutorService pool = Executors.newFixedThreadPool(6);
    private final Map<String, Observacion> ultimas = new ConcurrentHashMap<>();
    private final Deque<Observacion> historial = new ArrayDeque<>();
    private volatile String estadoGeneral = "DESCONOCIDO";
    private volatile String ultimaRevision;

    public SaludService(MonitorProperties props, ClienteHttpSalud cliente, AlertaService alertas) {
        this.props = props;
        this.cliente = cliente;
        this.alertas = alertas;
    }

    @PreDestroy
    void cerrar() {
        pool.shutdownNow();
    }

    /** fixedDelay: la siguiente ronda empieza N ms DESPUES de terminar la anterior. */
    @Scheduled(fixedDelayString = "${monitor.intervalo-ms:5000}")
    public void verificar() {
        List<CompletableFuture<Observacion>> tareas = new ArrayList<>();
        tareas.add(CompletableFuture.supplyAsync(
                () -> cliente.sondear(NGINX, props.getNginx().getUrl()), pool));
        for (Instancia i : props.getInstancias()) {
            tareas.add(CompletableFuture.supplyAsync(
                    () -> cliente.sondear(componente(i), i.getUrl()), pool));
        }
        for (Servicio sv : props.getServicios()) {
            tareas.add(CompletableFuture.supplyAsync(
                    () -> cliente.sondear(sv.getNombre(), sv.getUrl(), sv.getCodigosOk()), pool));
        }

        String ts = null;
        for (CompletableFuture<Observacion> t : tareas) {
            Observacion o = t.join();
            ts = o.fechaHora();
            ultimas.put(o.componente(), o);
            guardarHistorial(o);
            alertas.registrarEstado(o.componente(), o.estado(), o.fechaHora());
        }

        estadoGeneral = calcularEstadoGeneral();
        if (ts != null) {
            alertas.registrarEstado("ESTADO_GENERAL", estadoGeneral, ts);
            ultimaRevision = ts;
        }
    }

    private String calcularEstadoGeneral() {
        Observacion n = ultimas.get(NGINX);
        if (n == null) return "DESCONOCIDO";
        if (!"UP".equals(n.estado())) return "NGINX_DOWN";
        long arriba = props.getInstancias().stream()
                .filter(i -> {
                    Observacion o = ultimas.get(componente(i));
                    return o != null && "UP".equals(o.estado());
                }).count();
        if (arriba == props.getInstancias().size()) return "NORMAL";
        if (arriba == 0) return "SIN_BACKENDS";
        return "DEGRADADO";
    }

    // ---------- lectura para los controladores ----------

    public EstadoResponse estado() {
        Observacion n = ultimas.get(NGINX);
        String nginx = n == null ? "DESCONOCIDO" : n.estado();
        List<InstanciaResumen> lista = new ArrayList<>();
        for (Instancia i : props.getInstancias()) {
            Observacion o = ultimas.get(componente(i));
            lista.add(new InstanciaResumen(i.getPuerto(),
                    o == null ? "DESCONOCIDO" : o.estado(),
                    o == null ? null : o.latenciaMs()));
        }
        List<InstanciaResumen> complementarios = new ArrayList<>();
        for (Servicio sv : props.getServicios()) {
            Observacion o = ultimas.get(sv.getNombre());
            complementarios.add(new InstanciaResumen(sv.getPuerto(),
                    o == null ? "DESCONOCIDO" : o.estado(),
                    o == null ? null : o.latenciaMs()));
        }
        return new EstadoResponse(nginx, estadoGeneral, lista, complementarios, ultimaRevision);
    }

    public List<InstanciaResponse> instancias() {
        List<InstanciaResponse> lista = new ArrayList<>();
        for (Instancia i : props.getInstancias()) {
            Observacion o = ultimas.get(componente(i));
            lista.add(new InstanciaResponse(
                    i.getNombre(), i.getPuerto(), i.getUrl(),
                    o == null ? "DESCONOCIDO" : o.estado(),
                    o == null ? null : o.latenciaMs(),
                    o == null ? null : o.codigoHttp(),
                    o == null ? null : o.fechaHora()));
        }
        return lista;
    }

    /** Servicios complementarios de la APE 04 (FastAPI y notificaciones). */
    public List<ServicioResponse> servicios() {
        List<ServicioResponse> lista = new ArrayList<>();
        for (Servicio sv : props.getServicios()) {
            Observacion o = ultimas.get(sv.getNombre());
            lista.add(new ServicioResponse(
                    sv.getNombre(), sv.getDescripcion(), sv.getPuerto(), sv.getUrl(),
                    o == null ? "DESCONOCIDO" : o.estado(),
                    o == null ? null : o.latenciaMs(),
                    o == null ? null : o.codigoHttp(),
                    "UP si responde con " + sv.getCodigosOk(),
                    o == null ? null : o.fechaHora()));
        }
        return lista;
    }

    /** Observaciones del ultimo sondeo de NGINX (para la interfaz). */
    public Observacion nginx() {
        return ultimas.get(NGINX);
    }

    public synchronized List<Observacion> historial(int limite) {
        int n = Math.max(1, Math.min(limite, MAX_HISTORIAL));
        List<Observacion> todas = new ArrayList<>(historial);   // mas reciente primero
        return todas.subList(0, Math.min(n, todas.size()));
    }

    private synchronized void guardarHistorial(Observacion o) {
        historial.addFirst(o);
        while (historial.size() > MAX_HISTORIAL) {
            historial.removeLast();
        }
    }

    private String componente(Instancia i) {
        return "VEHICULOS_" + i.getNombre();
    }
}
