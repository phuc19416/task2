package com.example.goldprice.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import com.example.goldprice.config.KafkaConfig;
import com.example.goldprice.dto.ErrorResponse;
import com.example.goldprice.dto.SummaryResponse;
import com.example.goldprice.dto.TopBuyerResponse;
import com.example.goldprice.dto.TopProductResponse;
import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.service.AnalyticsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EmbeddedKafka(topics = KafkaConfig.PURCHASE_EVENTS_TOPIC, partitions = 1)
class KafkaConsumerIntegrationTest {

    private static final Path ROCKSDB_PATH = createTempDirectory();

    @Autowired
    private KafkaTemplate<String, String> kafkaTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AnalyticsService analyticsService;

    @Autowired
    private TestRestTemplate restTemplate;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", () -> "${spring.embedded.kafka.brokers}");
        registry.add("spring.kafka.consumer.group-id", () -> "purchase-kafka-it");
        registry.add("app.rocksdb.path", () -> ROCKSDB_PATH.toString());
    }

    @Test
    void consumesValidKafkaEventAndContinuesAfterBadPayloadWithoutDoubleCountingDuplicate() throws Exception {
        String orderId = "ORD-KAFKA-" + UUID.randomUUID();
        kafkaTemplate.send(KafkaConfig.PURCHASE_EVENTS_TOPIC, "bad",
                        "{\"orderId\":\"bad\",\"purchasedAt\":\"not-a-date\"}")
                .get(10, TimeUnit.SECONDS);

        PurchaseEvent event = new PurchaseEvent(
                orderId,
                "BUYER-KAFKA",
                "Kafka Buyer",
                "P-KAFKA",
                "Kafka Product",
                new BigDecimal("100000"),
                2,
                Instant.now());
        String payload = objectMapper.writeValueAsString(event);
        kafkaTemplate.send(KafkaConfig.PURCHASE_EVENTS_TOPIC, orderId, payload).get(10, TimeUnit.SECONDS);

        SummaryResponse stored = waitForTotalProducts(2);
        assertThat(stored.uniqueBuyerCount()).isEqualTo(1);
        assertThat(stored.totalRevenue()).isEqualByComparingTo("200000");
        ResponseEntity<SummaryResponse> summaryResponse =
                restTemplate.getForEntity("/api/analytics/summary", SummaryResponse.class);
        ResponseEntity<TopProductResponse[]> productsResponse =
                restTemplate.getForEntity("/api/analytics/top-products?limit=5", TopProductResponse[].class);
        ResponseEntity<TopBuyerResponse[]> buyersResponse =
                restTemplate.getForEntity("/api/analytics/top-buyers?limit=5", TopBuyerResponse[].class);
        ResponseEntity<ErrorResponse> badLimitResponse =
                restTemplate.getForEntity("/api/analytics/top-products?limit=0", ErrorResponse.class);

        assertThat(summaryResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(summaryResponse.getBody().totalProductsSold()).isEqualTo(2);
        assertThat(productsResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(productsResponse.getBody()).singleElement()
                .satisfies(product -> assertThat(product.totalQuantitySold()).isEqualTo(2));
        assertThat(buyersResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(buyersResponse.getBody()).singleElement()
                .satisfies(buyer -> assertThat(buyer.totalSpent()).isEqualByComparingTo("200000"));
        assertThat(badLimitResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(badLimitResponse.getBody().error()).isEqualTo("BAD_REQUEST");

        kafkaTemplate.send(KafkaConfig.PURCHASE_EVENTS_TOPIC, orderId, payload).get(10, TimeUnit.SECONDS);
        SummaryResponse afterDuplicate = waitForTotalProducts(2);
        assertThat(afterDuplicate.uniqueBuyerCount()).isEqualTo(1);
        assertThat(afterDuplicate.totalProductsSold()).isEqualTo(2);
        assertThat(afterDuplicate.totalRevenue()).isEqualByComparingTo("200000");
    }

    private SummaryResponse waitForTotalProducts(long expected) throws InterruptedException {
        for (int attempt = 0; attempt < 100; attempt++) {
            SummaryResponse summary = analyticsService.getSummary();
            if (summary.totalProductsSold() == expected) {
                return summary;
            }
            Thread.sleep(100);
        }
        fail("Kafka consumer did not produce expected totalProductsSold=" + expected);
        throw new IllegalStateException("unreachable");
    }

    private static Path createTempDirectory() {
        try {
            return Files.createTempDirectory("purchase-kafka-it-rocksdb-");
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create temporary RocksDB directory", exception);
        }
    }
}
