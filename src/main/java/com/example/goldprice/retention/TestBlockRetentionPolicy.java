package com.example.goldprice.retention;

import com.example.goldprice.config.AppTimeProperties;
import com.example.goldprice.config.RetentionProperties;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.retention", name = "mode", havingValue = "TEST_BLOCK")
public class TestBlockRetentionPolicy implements RetentionPolicy {

    private static final DateTimeFormatter WINDOW_ID_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ssXXX");

    private final Clock clock;
    private final ZoneId zoneId;
    private final long blockSeconds;

    public TestBlockRetentionPolicy(
            Clock clock,
            AppTimeProperties appTimeProperties,
            RetentionProperties retentionProperties) {
        this.clock = clock;
        this.zoneId = appTimeProperties.zoneId();
        this.blockSeconds = Math.multiplyExact(retentionProperties.testBlockMinutes(), 60L);
    }

    @Override
    public RetentionWindow currentWindow() {
        Instant now = Instant.now(clock);
        long startEpochSecond = Math.floorDiv(now.getEpochSecond(), blockSeconds) * blockSeconds;
        Instant start = Instant.ofEpochSecond(startEpochSecond);
        Instant end = start.plusSeconds(blockSeconds);
        OffsetDateTime startAtOffset = start.atZone(zoneId).toOffsetDateTime();
        return new RetentionWindow(
                RetentionMode.TEST_BLOCK,
                WINDOW_ID_FORMAT.format(startAtOffset),
                start,
                end,
                zoneId);
    }
}
