package ec.edu.uta.monitor_balancer_service.model;

public record Alerta(
        String timestamp,
        String componente,
        String estadoAnterior,
        String estadoNuevo,
        String mensaje) {}
