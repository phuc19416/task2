package com.example.goldprice.retention;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Objects;

public record RetentionWindow(
        RetentionMode type,
        String windowId,
        Instant start,
        Instant end,
        ZoneId zoneId) {

    public RetentionWindow {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(windowId, "windowId must not be null");
        Objects.requireNonNull(start, "start must not be null");
        Objects.requireNonNull(end, "end must not be null");
        Objects.requireNonNull(zoneId, "zoneId must not be null");
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("window end must be after window start");
        }
    }

    public boolean contains(Instant timestamp) {
        return timestamp != null && !timestamp.isBefore(start) && timestamp.isBefore(end);
    }

    public OffsetDateTime startAtOffset() {
        return start.atZone(zoneId).toOffsetDateTime();
    }

    public OffsetDateTime endAtOffset() {
        return end.atZone(zoneId).toOffsetDateTime();
    }
}
