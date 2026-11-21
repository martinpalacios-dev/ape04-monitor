package ec.edu.uta.monitor_balancer_service.dto;

/** Estado de un servicio complementario de la APE 04. */
public record ServicioResponse(
        String nombre,
        String descripcion,
        Integer puerto,
        String urlConsultada,
        String estado,
        Long latenciaMs,
        Integer codigoHttp,
        String criterio,
        String ultimaRevision) {}
