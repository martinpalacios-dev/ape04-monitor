package ec.edu.uta.monitor_balancer_service.dto;

public record EstadisticasResponse(
        String inicioVentana,
        String finVentana,
        String criterioVentana,
        long totalPeticiones,
        long respuestas2xx,
        long respuestas4xx,
        long respuestas5xx,
        long otrasRespuestas,
        Double promedioRespuestaMs,
        boolean logDisponible) {}
