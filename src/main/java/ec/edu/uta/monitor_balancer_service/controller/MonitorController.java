package ec.edu.uta.monitor_balancer_service.controller;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import ec.edu.uta.monitor_balancer_service.dto.AlertasResponse;
import ec.edu.uta.monitor_balancer_service.dto.BalanceoResponse;
import ec.edu.uta.monitor_balancer_service.dto.EstadisticasResponse;
import ec.edu.uta.monitor_balancer_service.dto.EstadoResponse;
import ec.edu.uta.monitor_balancer_service.dto.InstanciaResponse;
import ec.edu.uta.monitor_balancer_service.dto.ServicioResponse;
import ec.edu.uta.monitor_balancer_service.model.Alerta;
import ec.edu.uta.monitor_balancer_service.model.Observacion;
import ec.edu.uta.monitor_balancer_service.service.AlertaService;
import ec.edu.uta.monitor_balancer_service.service.LogNginxService;
import ec.edu.uta.monitor_balancer_service.service.SaludService;

@RestController
@RequestMapping("/api/monitor")
public class MonitorController {

    private final SaludService salud;
    private final LogNginxService logs;
    private final AlertaService alertas;

    public MonitorController(SaludService salud, LogNginxService logs, AlertaService alertas) {
        this.salud = salud;
        this.logs = logs;
        this.alertas = alertas;
    }

    @GetMapping("/estado")
    public EstadoResponse estado() {
        return salud.estado();
    }

    @GetMapping("/instancias")
    public List<InstanciaResponse> instancias() {
        return salud.instancias();
    }

    /** APE 04: FastAPI (ventas/compradores) y notificaciones-service. */
    @GetMapping("/servicios")
    public List<ServicioResponse> servicios() {
        return salud.servicios();
    }

    /** Ultima observacion de NGINX (/nginx-ping): estado, latencia y codigo. */
    @GetMapping("/nginx")
    public Observacion nginx() {
        return salud.nginx();
    }

    /** Opcional: ?desde=2026-10-26T20:00:00-05:00&hasta=... (por defecto, ultimos N minutos). */
    @GetMapping("/balanceo")
    public BalanceoResponse balanceo(@RequestParam(required = false) String desde,
                                     @RequestParam(required = false) String hasta) {
        return logs.balanceo(fecha(desde), fecha(hasta));
    }

    @GetMapping("/estadisticas")
    public EstadisticasResponse estadisticas(@RequestParam(required = false) String desde,
                                             @RequestParam(required = false) String hasta) {
        return logs.estadisticas(fecha(desde), fecha(hasta));
    }

    @GetMapping("/alertas")
    public AlertasResponse alertas() {
        List<Alerta> lista = alertas.ultimas();
        return new AlertasResponse(lista.size(), lista,
                "Historial en memoria (ultimos 20 eventos): se pierde al reiniciar el monitor.");
    }

    /** Extra: ultimas verificaciones individuales (fecha, destino, estado, latencia). */
    @GetMapping("/historial")
    public List<Observacion> historial(@RequestParam(defaultValue = "50") int limite) {
        return salud.historial(limite);
    }

    private OffsetDateTime fecha(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try {
            // un "+" sin codificar llega como espacio en la URL
            return OffsetDateTime.parse(valor.trim().replace(' ', '+'));
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Fecha invalida. Use ISO-8601 con zona, ej: 2026-10-26T20:00:00-05:00");
        }
    }
}
