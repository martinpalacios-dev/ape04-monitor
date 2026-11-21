package ec.edu.uta.monitor_balancer_service.dto;

import java.util.List;

import ec.edu.uta.monitor_balancer_service.model.Alerta;

public record AlertasResponse(int cantidad, List<Alerta> alertas, String nota) {}
