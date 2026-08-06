package com.example.goldprice.model;

import com.example.goldprice.retention.RetentionWindow;
import java.time.Instant;

public record WindowMetadata(
        String windowId,
        String windowType,
        Instant windowStart,
        Instant windowEnd) {

    public static WindowMetadata from(RetentionWindow window) {
        return new WindowMetadata(
                window.windowId(),
                window.type().name(),
                window.start(),
                window.end());
    }
}
