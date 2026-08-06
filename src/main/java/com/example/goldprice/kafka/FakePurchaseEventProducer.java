package com.example.goldprice.kafka;

import com.example.goldprice.config.FakeDataProperties;
import com.example.goldprice.config.KafkaConfig;
import com.example.goldprice.model.PurchaseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Deliberately profile-gated helper for manually exercising a local Kafka
 * environment. It never starts under the default production profile.
 */
@Component
@Profile("fake-data")
public class FakePurchaseEventProducer {

    private static final Logger LOGGER = LoggerFactory.getLogger(FakePurchaseEventProducer.class);
    private static final List<Buyer> BUYERS = List.of(
            new Buyer("BUYER-001", "Nguyễn Văn An"),
            new Buyer("BUYER-002", "Trần Thị Bình"),
            new Buyer("BUYER-003", "Lê Minh Châu"));
    private static final List<Product> PRODUCTS = List.of(
            new Product("P-IPHONE-15", "iPhone 15", new BigDecimal("20000000")),
            new Product("P-AIRPODS-PRO", "AirPods Pro", new BigDecimal("6000000")),
            new Product("P-IPAD-AIR", "iPad Air", new BigDecimal("15000000")));

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final FakeDataProperties fakeDataProperties;
    private final AtomicInteger emitted = new AtomicInteger();

    public FakePurchaseEventProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            Clock clock,
            FakeDataProperties fakeDataProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.fakeDataProperties = fakeDataProperties;
    }

    @Scheduled(
            initialDelayString = "${app.fake-data.interval-ms:1000}",
            fixedDelayString = "${app.fake-data.interval-ms:1000}")
    public void publishNextEvent() {
        if (emitted.get() >= fakeDataProperties.eventCount()) {
            return;
        }
        PurchaseEvent event = randomEvent();
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(KafkaConfig.PURCHASE_EVENTS_TOPIC, event.orderId(), payload)
                    .whenComplete((result, exception) -> {
                        if (exception == null) {
                            LOGGER.info("Published fake purchase event orderId={}", event.orderId());
                        } else {
                            LOGGER.error("Could not publish fake purchase event orderId={}", event.orderId(), exception);
                        }
                    });
            emitted.incrementAndGet();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize fake purchase event", exception);
        }
    }

    private PurchaseEvent randomEvent() {
        Buyer buyer = BUYERS.get(ThreadLocalRandom.current().nextInt(BUYERS.size()));
        Product product = PRODUCTS.get(ThreadLocalRandom.current().nextInt(PRODUCTS.size()));
        int quantity = ThreadLocalRandom.current().nextInt(1, 4);
        return new PurchaseEvent(
                "FAKE-" + UUID.randomUUID(),
                buyer.id(),
                buyer.name(),
                product.id(),
                product.name(),
                product.unitPrice(),
                quantity,
                Instant.now(clock));
    }

    private record Buyer(String id, String name) {
    }

    private record Product(String id, String name, BigDecimal unitPrice) {
    }
}
