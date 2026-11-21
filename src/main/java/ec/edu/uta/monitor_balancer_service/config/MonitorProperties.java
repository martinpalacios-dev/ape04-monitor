package ec.edu.uta.monitor_balancer_service.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/** Configuracion del monitor (prefijo "monitor" en application.properties). */
@Component
@ConfigurationProperties(prefix = "monitor")
public class MonitorProperties {

    private long intervaloMs = 5000;
    private int timeoutConexionMs = 2000;
    private int timeoutLecturaMs = 2000;
    private Nginx nginx = new Nginx();
    private List<Instancia> instancias = new ArrayList<>();
    private List<Servicio> servicios = new ArrayList<>();
    private Log log = new Log();

    public long getIntervaloMs() { return intervaloMs; }
    public void setIntervaloMs(long intervaloMs) { this.intervaloMs = intervaloMs; }
    public int getTimeoutConexionMs() { return timeoutConexionMs; }
    public void setTimeoutConexionMs(int v) { this.timeoutConexionMs = v; }
    public int getTimeoutLecturaMs() { return timeoutLecturaMs; }
    public void setTimeoutLecturaMs(int v) { this.timeoutLecturaMs = v; }
    public Nginx getNginx() { return nginx; }
    public void setNginx(Nginx nginx) { this.nginx = nginx; }
    public List<Instancia> getInstancias() { return instancias; }
    public void setInstancias(List<Instancia> instancias) { this.instancias = instancias; }
    public List<Servicio> getServicios() { return servicios; }
    public void setServicios(List<Servicio> servicios) { this.servicios = servicios; }
    public Log getLog() { return log; }
    public void setLog(Log log) { this.log = log; }

    public static class Nginx {
        private String url;
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    public static class Instancia {
        private String nombre;
        private int puerto;
        private String url;
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public int getPuerto() { return puerto; }
        public void setPuerto(int puerto) { this.puerto = puerto; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
    }

    /**
     * Servicio complementario de la APE 04 (FastAPI, notificaciones).
     * codigosOk: codigos HTTP que demuestran que el proceso responde (por defecto 200).
     */
    public static class Servicio {
        private String nombre;
        private String descripcion;
        private int puerto;
        private String url;
        private List<Integer> codigosOk = new ArrayList<>(List.of(200));
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getDescripcion() { return descripcion; }
        public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
        public int getPuerto() { return puerto; }
        public void setPuerto(int puerto) { this.puerto = puerto; }
        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }
        public List<Integer> getCodigosOk() { return codigosOk; }
        public void setCodigosOk(List<Integer> codigosOk) { this.codigosOk = codigosOk; }
    }

    public static class Log {
        private String ruta;
        private int ventanaMinutos = 60;
        public String getRuta() { return ruta; }
        public void setRuta(String ruta) { this.ruta = ruta; }
        public int getVentanaMinutos() { return ventanaMinutos; }
        public void setVentanaMinutos(int v) { this.ventanaMinutos = v; }
    }
}
