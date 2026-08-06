package com.example.goldprice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String PURCHASE_EVENTS_TOPIC = "purchase-events";

    @Bean
    NewTopic purchaseEventsTopic() {
        return TopicBuilder.name(PURCHASE_EVENTS_TOPIC)
                .partitions(1)
                .replicas(1)
                .build();
    }
}
