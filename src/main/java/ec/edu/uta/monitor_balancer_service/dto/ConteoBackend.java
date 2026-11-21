package ec.edu.uta.monitor_balancer_service.dto;

public record ConteoBackend(String nombre, Integer puerto, long solicitudes, double porcentaje) {}
