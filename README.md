# APE 04 · Monitor de la arquitectura (ape04-monitor)

Web API de monitoreo **independiente** (Spring Boot, puerto **8083**) adaptada del `monitor-balancer-service` de la APE 03 a la arquitectura de la APE 04, con una **interfaz web sencilla** en `http://127.0.0.1:8083/`.

El monitor **observa, mide y alerta**: no cambia pesos de NGINX, no reinicia procesos y no se ubica entre los clientes y las APIs. Sigue respondiendo aunque NGINX esté detenido.

## Qué se reutilizó de la APE 03 y qué se adaptó
| Se reutilizó sin cambios | Se adaptó para la APE 04 |
|---|---|
| Sondeo `@Scheduled` cada 5 s con timeouts de 2 s | Instancias A/B en **8092/8093** (antes 8084/8082) |
| Clasificación UP / DOWN / ERROR_ACCESO (401/403 no es caída) | Servicios complementarios: **FastAPI 8000** y **notificaciones 8095** |
| Estado general NORMAL / DEGRADADO / SIN_BACKENDS / NGINX_DOWN | Endpoints nuevos `/api/monitor/servicios` y `/api/monitor/nginx` |
| Parser del `access_log` (una línea = una solicitud; reintentos → último upstream) | Interfaz web en `static/index.html` |
| Alertas en memoria (últimas 20, sin duplicados) | `serviciosComplementarios` en `/api/monitor/estado` |

## Destinos vigilados
| Componente | URL consultada | Criterio |
|---|---|---|
| NGINX | `http://127.0.0.1:8090/nginx-ping` | 2xx = UP |
| Vehículos A (peso 3) | `http://127.0.0.1:8092/actuator/health` | 2xx = UP; 401/403 = ERROR_ACCESO |
| Vehículos B (peso 1) | `http://127.0.0.1:8093/actuator/health` | igual que A |
| FastAPI (ventas y compradores) | `http://127.0.0.1:8000/health` | 200 = UP |
| notificaciones-service | `http://127.0.0.1:8095/api/notificaciones?limit=1` | 200 o **401** = UP |

notificaciones-service no expone `/actuator/health` (responde 404). Por eso se consulta su endpoint real **sin token**: un 401 demuestra que el proceso y su filtro de seguridad responden. El monitor nunca envía credenciales. Los servicios complementarios no alteran el estado general, que la guía define solo con NGINX y A/B, pero sí generan alertas.

## Endpoints (GET)
| Endpoint | Contenido |
|---|---|
| `/api/monitor/estado` | nginx, estadoGeneral, instancias A/B, serviciosComplementarios, ultimaRevision |
| `/api/monitor/instancias` | puerto, URL, estado, latenciaMs (o null), código HTTP y última revisión |
| `/api/monitor/servicios` | lo mismo para FastAPI y notificaciones, con el criterio usado |
| `/api/monitor/nginx` | última observación de `/nginx-ping` |
| `/api/monitor/balanceo?desde=&hasta=` | ventana, total, solicitudes y % por backend, sin upstream y fallo de upstream |
| `/api/monitor/estadisticas?desde=&hasta=` | total, 2xx/4xx/5xx, promedio en ms y criterio de ventana |
| `/api/monitor/alertas` | últimos 20 cambios de estado |
| `/api/monitor/historial?limite=50` | últimas verificaciones individuales |

`desde` y `hasta` usan ISO-8601 con zona, por ejemplo `2026-11-21T10:00:00-05:00`. Sin parámetros se usan los últimos 60 minutos.

## Requisito en NGINX (ya configurado)
```nginx
log_format monitor '$time_iso8601|$request_method|$uri|$status|$upstream_addr|$upstream_status|$request_time|$upstream_response_time';
access_log logs/monitor_access.log monitor if=$log_vehiculos;
upstream vehiculos_backend {
    server 127.0.0.1:8092 weight=3 max_fails=1 fail_timeout=10s;
    server 127.0.0.1:8093 weight=1 max_fails=1 fail_timeout=10s;
}
```
La ruta del log se configura en `monitor.log.ruta`. El formato no registra Authorization ni cuerpos.

## Ejecución
```bash
mvn spring-boot:run
```
Abrir `http://127.0.0.1:8083/`. Si el monitor de la APE 03 está corriendo, deténgalo antes, porque usa el mismo puerto.

## Interfaz
Muestra el estado general (con color, ícono y texto), una tarjeta por componente con estado, latencia, código HTTP y URL, el reparto A/B con la referencia 75 %/25 %, los códigos 2xx/4xx/5xx, el promedio y las alertas. Se actualiza cada 5 s sin solapar peticiones, se puede pausar y avisa si el monitor no responde. Para medir una prueba aislada (por ejemplo, 100 GET), pulse «Marcar inicio ahora»: la ventana empieza en ese instante. El diseño es adaptable desde 320 px y usa la misma paleta que los demás clientes.

## Limitaciones conocidas
- Historial y alertas en memoria: se pierden al reiniciar el monitor.
- Detección con un retraso de hasta un intervalo (5 s) más el timeout (2 s).
- El reparto se mide con el log de NGINX: solo cuenta tráfico que entró por 8090 y las rutas de vehículos (`$log_vehiculos`).
- No hay orquestación automática: el monitor no reinicia servicios.
