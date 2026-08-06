package com.example.goldprice.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppTimeProperties(String timezone) {

    public AppTimeProperties {
        timezone = timezone == null || timezone.isBlank() ? "Asia/Ho_Chi_Minh" : timezone;
    }

    public ZoneId zoneId() {
        return ZoneId.of(timezone);
    }
}
