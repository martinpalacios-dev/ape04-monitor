package ec.edu.uta.monitor_balancer_service.client;

import java.util.Collection;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import ec.edu.uta.monitor_balancer_service.model.Observacion;
import ec.edu.uta.monitor_balancer_service.util.Fechas;

/**
 * Componente tecnico que hace la peticion HTTP a un destino y clasifica el resultado.
 *
 *  2xx          -> UP
 *  401 / 403    -> ERROR_ACCESO (responde, pero por configuracion de acceso; NO es caida)
 *  5xx          -> DOWN
 *  otro 3xx/4xx -> ERROR_ACCESO
 *  sin respuesta / timeout / conexion rechazada -> DOWN (latencia null)
 */
@Component
public class ClienteHttpSalud {

    private final RestClient client;

    public ClienteHttpSalud(RestClient restClientMonitor) {
        this.client = restClientMonitor;
    }

    public Observacion sondear(String componente, String url) {
        return sondear(componente, url, null);
    }

    /**
     * Variante para servicios complementarios: los codigos de codigosOk cuentan como UP
     * (por ejemplo, 401 de un endpoint protegido demuestra que el proceso responde).
     */
    public Observacion sondear(String componente, String url, Collection<Integer> codigosOk) {
        String ts = Fechas.ahora();
        long inicio = System.nanoTime();
        try {
            // exchange() no lanza excepcion por 4xx/5xx: permite leer el codigo.
            Integer codigo = client.get().uri(url)
                    .exchange((req, res) -> res.getStatusCode().value());
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            String estado = codigosOk != null && codigosOk.contains(codigo) ? "UP" : clasificar(codigo);
            return new Observacion(ts, componente, url, estado, ms, codigo);
        } catch (Exception e) {
            // conexion rechazada, timeout, host inalcanzable...
            return new Observacion(ts, componente, url, "DOWN", null, null);
        }
    }

    private String clasificar(int codigo) {
        if (codigo >= 200 && codigo < 300) return "UP";
        if (codigo == 401 || codigo == 403) return "ERROR_ACCESO";
        if (codigo >= 500) return "DOWN";
        return "ERROR_ACCESO";
    }
}
