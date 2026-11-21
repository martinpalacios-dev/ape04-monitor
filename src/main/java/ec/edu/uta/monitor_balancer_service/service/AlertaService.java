package ec.edu.uta.monitor_balancer_service.service;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import ec.edu.uta.monitor_balancer_service.model.Alerta;

/**
 * Guarda en MEMORIA los ultimos 20 cambios de estado.
 * Solo registra cuando el estado de un componente cambia: una verificacion
 * sin cambios no genera alerta. Se pierde al reiniciar el monitor.
 */
@Service
public class AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);
    private static final int MAX = 20;

    private final Map<String, String> ultimoEstado = new HashMap<>();
    private final Deque<Alerta> alertas = new ArrayDeque<>();

    public synchronized void registrarEstado(String componente, String nuevo, String timestamp) {
        String previo = ultimoEstado.get(componente);
        if (nuevo.equals(previo)) {
            return;   // sin cambio: no hay alerta
        }
        ultimoEstado.put(componente, nuevo);
        String anterior = previo == null ? "DESCONOCIDO" : previo;
        Alerta a = new Alerta(timestamp, componente, anterior, nuevo,
                mensaje(componente, anterior, nuevo));
        alertas.addFirst(a);
        while (alertas.size() > MAX) {
            alertas.removeLast();
        }
        log.info("ALERTA {} {} -> {}", componente, anterior, nuevo);
    }

    public synchronized List<Alerta> ultimas() {
        return List.copyOf(alertas);
    }

    private String mensaje(String componente, String anterior, String nuevo) {
        if ("DESCONOCIDO".equals(anterior)) {
            return "Primera observacion de " + componente + ": " + nuevo;
        }
        if ("DOWN".equals(nuevo) || "NGINX_DOWN".equals(nuevo)) {
            return componente + " dejo de responder (" + anterior + " -> " + nuevo + ")";
        }
        if ("UP".equals(nuevo) || "NORMAL".equals(nuevo)) {
            return componente + " se recupero (" + anterior + " -> " + nuevo + ")";
        }
        return componente + " cambio de " + anterior + " a " + nuevo;
    }
}
