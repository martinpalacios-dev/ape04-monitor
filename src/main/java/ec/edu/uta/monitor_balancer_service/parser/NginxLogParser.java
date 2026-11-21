package ec.edu.uta.monitor_balancer_service.parser;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.springframework.stereotype.Component;

import ec.edu.uta.monitor_balancer_service.model.RegistroLog;

/**
 * Parser del log_format "monitor" de NGINX:
 * $time_iso8601|$request_method|$uri|$status|$upstream_addr|$upstream_status|$request_time|$upstream_response_time
 *
 * Con reintentos, $upstream_addr y $upstream_status traen varios valores
 * ("127.0.0.1:8082, 127.0.0.1:8084"): la linea sigue siendo UNA solicitud
 * y se atribuye al ULTIMO upstream.
 */
@Component
public class NginxLogParser {

    public Optional<RegistroLog> parsear(String linea) {
        if (linea == null || linea.isBlank()) return Optional.empty();
        String[] c = linea.split("\\|", -1);
        if (c.length < 8) return Optional.empty();
        try {
            OffsetDateTime hora = OffsetDateTime.parse(c[0].trim());
            int status = Integer.parseInt(c[3].trim());
            String addr = ultimo(c[4]);
            String st = ultimo(c[5]);
            Integer upstreamStatus = st == null ? null : Integer.valueOf(st);
            String rt = c[6].trim();
            Double requestMs = "-".equals(rt) || rt.isEmpty() ? null : Double.parseDouble(rt) * 1000.0;
            return Optional.of(new RegistroLog(hora, c[1].trim(), c[2].trim(), status,
                    addr, upstreamStatus, requestMs));
        } catch (RuntimeException e) {
            return Optional.empty();   // linea mal formada: se ignora
        }
    }

    /** Ultimo valor de un campo con varios intentos; null si es "-" o vacio. */
    private String ultimo(String campo) {
        if (campo == null) return null;
        String[] partes = campo.trim().split("\\s*[,:]\\s+");
        String v = partes[partes.length - 1].trim();
        return v.isEmpty() || "-".equals(v) ? null : v;
    }
}
