package ec.edu.uta.monitor_balancer_service.dto;

import java.util.List;

public record BalanceoResponse(
        String inicioVentana,
        String finVentana,
        long totalSolicitudes,
        List<ConteoBackend> backends,
        long sinUpstream,
        double porcentajeSinUpstream,
        long falloUpstream,
        double porcentajeFalloUpstream,
        long otrosUpstream,
        boolean logDisponible,
        String nota) {}
