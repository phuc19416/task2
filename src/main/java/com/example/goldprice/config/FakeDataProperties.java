package com.example.goldprice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "app.fake-data")
public record FakeDataProperties(
        @DefaultValue("20") int eventCount,
        @DefaultValue("1000") long intervalMs) {

    public FakeDataProperties {
        if (eventCount < 1) {
            throw new IllegalArgumentException("app.fake-data.event-count must be greater than zero");
        }
        if (intervalMs < 1) {
            throw new IllegalArgumentException("app.fake-data.interval-ms must be greater than zero");
        }
    }
}
