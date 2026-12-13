package com.etiqa.emoney.common;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component("ui")
public class Presentation {
    public static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");
    private static final DateTimeFormatter DATES = DateTimeFormatter
            .ofPattern("dd MMM uuuu, h:mm a", Locale.ENGLISH).withZone(MALAYSIA);

    public String date(Instant instant) {
        return DATES.format(instant);
    }

    public String money(BigDecimal amount) {
        return String.format(Locale.ENGLISH, "RM %,.2f", amount);
    }
}
