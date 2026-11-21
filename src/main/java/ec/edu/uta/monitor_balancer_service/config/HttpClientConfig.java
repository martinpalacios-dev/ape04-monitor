package ec.edu.uta.monitor_balancer_service.config;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Cliente HTTP con timeouts finitos de conexion y lectura. */
@Configuration
public class HttpClientConfig {

    @Bean
    public RestClient restClientMonitor(MonitorProperties props) {
        var f = new SimpleClientHttpRequestFactory();
        f.setConnectTimeout(Duration.ofMillis(props.getTimeoutConexionMs()));
        f.setReadTimeout(Duration.ofMillis(props.getTimeoutLecturaMs()));
        return RestClient.builder().requestFactory(f).build();
    }
}
