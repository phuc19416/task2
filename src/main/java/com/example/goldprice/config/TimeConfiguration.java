package com.example.goldprice.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeConfiguration {

    @Bean
    Clock clock(AppTimeProperties appTimeProperties) {
        return Clock.system(appTimeProperties.zoneId());
    }
}
