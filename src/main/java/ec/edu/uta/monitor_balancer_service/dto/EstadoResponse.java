package ec.edu.uta.monitor_balancer_service.dto;

import java.util.List;

public record EstadoResponse(
        String nginx,
        String estadoGeneral,
        List<InstanciaResumen> instancias,
        List<InstanciaResumen> serviciosComplementarios,
        String ultimaRevision) {}
