package com.example.goldprice.retention;

import com.example.goldprice.config.AppTimeProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.ZonedDateTime;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.retention", name = "mode", havingValue = "DAY", matchIfMissing = true)
public class DayRetentionPolicy implements RetentionPolicy {

    private final Clock clock;
    private final AppTimeProperties appTimeProperties;

    public DayRetentionPolicy(Clock clock, AppTimeProperties appTimeProperties) {
        this.clock = clock;
        this.appTimeProperties = appTimeProperties;
    }

    @Override
    public RetentionWindow currentWindow() {
        ZonedDateTime now = Instant.now(clock).atZone(appTimeProperties.zoneId());
        ZonedDateTime start = now.toLocalDate().atStartOfDay(appTimeProperties.zoneId());
        ZonedDateTime end = start.plusDays(1);
        return new RetentionWindow(
                RetentionMode.DAY,
                start.toLocalDate().toString(),
                start.toInstant(),
                end.toInstant(),
                appTimeProperties.zoneId());
    }
}
