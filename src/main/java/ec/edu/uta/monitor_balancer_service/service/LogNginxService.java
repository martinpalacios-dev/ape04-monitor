package ec.edu.uta.monitor_balancer_service.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import ec.edu.uta.monitor_balancer_service.config.MonitorProperties;
import ec.edu.uta.monitor_balancer_service.dto.BalanceoResponse;
import ec.edu.uta.monitor_balancer_service.dto.ConteoBackend;
import ec.edu.uta.monitor_balancer_service.dto.EstadisticasResponse;
import ec.edu.uta.monitor_balancer_service.model.RegistroLog;
import ec.edu.uta.monitor_balancer_service.parser.NginxLogParser;
import ec.edu.uta.monitor_balancer_service.util.Fechas;

/** Calcula metricas reales a partir del access_log de NGINX dentro de una ventana. */
@Service
public class LogNginxService {

    private static final String CRITERIO =
            "Solicitudes del access_log con hora entre inicio y fin de la ventana. "
          + "Una linea = una solicitud (con reintentos se atribuye al ultimo upstream). "
          + "Se excluyen /nginx-ping y /actuator.";

    private final MonitorProperties props;
    private final NginxLogParser parser;

    public LogNginxService(MonitorProperties props, NginxLogParser parser) {
        this.props = props;
        this.parser = parser;
    }

    public BalanceoResponse balanceo(OffsetDateTime desde, OffsetDateTime hasta) {
        OffsetDateTime fin = hasta != null ? hasta : OffsetDateTime.now();
        OffsetDateTime inicio = desde != null ? desde : fin.minusMinutes(props.getLog().getVentanaMinutos());
        List<RegistroLog> registros = leer(inicio, fin);

        Set<Integer> conocidos = new HashSet<>();
        props.getInstancias().forEach(i -> conocidos.add(i.getPuerto()));

        Map<Integer, Long> porPuerto = new HashMap<>();
        long sin = 0, fallo = 0, otros = 0;
        for (RegistroLog r : registros) {
            if (r.ultimoUpstream() == null) {
                sin++;                                   // NGINX respondio sin llamar a un backend
            } else if (r.status() >= 502 && r.status() <= 504) {
                fallo++;                                 // ningun backend pudo responder
            } else {
                Integer p = puertoDe(r.ultimoUpstream());
                if (p != null && conocidos.contains(p)) {
                    porPuerto.merge(p, 1L, Long::sum);
                } else {
                    otros++;
                }
            }
        }

        long total = registros.size();
        List<ConteoBackend> backends = props.getInstancias().stream()
                .map(i -> {
                    long n = porPuerto.getOrDefault(i.getPuerto(), 0L);
                    return new ConteoBackend(i.getNombre(), i.getPuerto(), n, pct(n, total));
                }).toList();

        return new BalanceoResponse(Fechas.formato(inicio), Fechas.formato(fin), total, backends,
                sin, pct(sin, total), fallo, pct(fallo, total), otros,
                logDisponible(),
                "falloUpstream = solicitudes con 502/503/504 (ningun backend respondio); no se atribuyen a A ni B.");
    }

    public EstadisticasResponse estadisticas(OffsetDateTime desde, OffsetDateTime hasta) {
        OffsetDateTime fin = hasta != null ? hasta : OffsetDateTime.now();
        OffsetDateTime inicio = desde != null ? desde : fin.minusMinutes(props.getLog().getVentanaMinutos());
        List<RegistroLog> registros = leer(inicio, fin);

        long c2 = 0, c4 = 0, c5 = 0, otras = 0;
        for (RegistroLog r : registros) {
            int s = r.status();
            if (s >= 200 && s < 300) c2++;
            else if (s >= 400 && s < 500) c4++;
            else if (s >= 500 && s < 600) c5++;
            else otras++;
        }

        double suma = 0;
        long conTiempo = 0;
        for (RegistroLog r : registros) {
            if (r.requestMs() != null) {
                suma += r.requestMs();
                conTiempo++;
            }
        }
        Double promedio = conTiempo == 0 ? null : Math.round(suma / conTiempo * 100.0) / 100.0;

        return new EstadisticasResponse(Fechas.formato(inicio), Fechas.formato(fin), CRITERIO,
                registros.size(), c2, c4, c5, otras, promedio, logDisponible());
    }

    public boolean logDisponible() {
        return Files.isReadable(Path.of(props.getLog().getRuta()));
    }

    private List<RegistroLog> leer(OffsetDateTime inicio, OffsetDateTime fin) {
        Path ruta = Path.of(props.getLog().getRuta());
        if (!Files.isReadable(ruta)) {
            return List.of();
        }
        try (Stream<String> lineas = Files.lines(ruta, StandardCharsets.ISO_8859_1)) {
            return lineas.map(parser::parsear)
                    .flatMap(Optional::stream)
                    .filter(r -> !r.hora().isBefore(inicio) && !r.hora().isAfter(fin))
                    .filter(r -> !r.uri().startsWith("/nginx-ping") && !r.uri().startsWith("/actuator"))
                    .toList();
        } catch (IOException | UncheckedIOException e) {
            return List.of();
        }
    }

    private Integer puertoDe(String addr) {
        int i = addr.lastIndexOf(':');
        if (i < 0) return null;
        try {
            return Integer.valueOf(addr.substring(i + 1).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private double pct(long parte, long total) {
        return total == 0 ? 0.0 : Math.round(parte * 10000.0 / total) / 100.0;
    }
}
