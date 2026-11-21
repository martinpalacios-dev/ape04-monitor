package ec.edu.uta.monitor_balancer_service.model;

import java.time.OffsetDateTime;

/**
 * Una linea del access_log de NGINX (una solicitud del cliente).
 * ultimoUpstream / ultimoUpstreamStatus corresponden al ULTIMO intento
 * (si hubo reintentos, es el que respondio finalmente).
 */
public record RegistroLog(
        OffsetDateTime hora,
        String metodo,
        String uri,
        int status,
        String ultimoUpstream,
        Integer ultimoUpstreamStatus,
        Double requestMs) {}
