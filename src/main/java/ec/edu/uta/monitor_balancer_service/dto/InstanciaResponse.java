package ec.edu.uta.monitor_balancer_service.dto;

public record InstanciaResponse(
        String nombre,
        Integer puerto,
        String urlConsultada,
        String estado,
        Long latenciaMs,
        Integer codigoHttp,
        String ultimaRevision) {}
