package ec.edu.uta.monitor_balancer_service.model;

/** Resultado de una verificacion HTTP a un destino. */
public record Observacion(
        String fechaHora,
        String componente,
        String url,
        String estado,
        Long latenciaMs,
        Integer codigoHttp) {}
