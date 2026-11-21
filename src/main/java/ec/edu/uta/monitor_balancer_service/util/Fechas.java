package ec.edu.uta.monitor_balancer_service.util;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

public final class Fechas {

    private Fechas() {}

    public static String ahora() {
        return formato(OffsetDateTime.now());
    }

    public static String formato(OffsetDateTime t) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(t.truncatedTo(ChronoUnit.MILLIS));
    }
}
