package com.example.goldprice.config;

import com.example.goldprice.retention.RetentionMode;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.retention")
public record RetentionProperties(
        @DefaultValue("DAY") RetentionMode mode,
        @DefaultValue("5") int testBlockMinutes,
        @DefaultValue("60000") long cleanupIntervalMs) {

    public RetentionProperties {
        if (testBlockMinutes < 1) {
            throw new IllegalArgumentException("app.retention.test-block-minutes must be greater than zero");
        }
        if (cleanupIntervalMs < 1) {
            throw new IllegalArgumentException("app.retention.cleanup-interval-ms must be greater than zero");
        }
    }
}
