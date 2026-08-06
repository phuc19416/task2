package com.example.goldprice.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.goldprice.config.RocksDbResource;
import com.example.goldprice.model.BuyerAggregate;
import com.example.goldprice.model.ProductAggregate;
import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.model.SummaryAggregate;
import com.example.goldprice.retention.RetentionMode;
import com.example.goldprice.retention.RetentionWindow;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RocksDbRepositoryIntegrationTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

    @TempDir
    Path tempDir;

    @Test
    void persistsAllOracleAggregatesAndMakesDuplicateOrderIdIdempotent() {
        try (RocksDbResource resource = RocksDbResource.open(tempDir.resolve("analytics"))) {
            RocksDbRepository repository = new RocksDbRepository(resource, OBJECT_MAPPER);
            RetentionWindow window = window("current");

            assertThat(repository.storeIfAbsent(window, event(
                    "ORD-1", "BUYER-A", "A", "P-X", "X", "100000", 2))).isTrue();
            assertThat(repository.storeIfAbsent(window, event(
                    "ORD-2", "BUYER-A", "A", "P-Y", "Y", "300000", 1))).isTrue();
            assertThat(repository.storeIfAbsent(window, event(
                    "ORD-3", "BUYER-B", "B", "P-X", "X", "100000", 4))).isTrue();
            assertThat(repository.storeIfAbsent(window, event(
                    "ORD-3", "BUYER-B", "B", "P-X", "X", "100000", 4))).isFalse();

            SummaryAggregate summary = repository.findSummary("current").orElseThrow();
            ProductAggregate productX = repository.findProductAggregates("current").stream()
                    .filter(product -> product.productId().equals("P-X"))
                    .findFirst()
                    .orElseThrow();
            BuyerAggregate buyerB = repository.findBuyerAggregates("current").stream()
                    .filter(buyer -> buyer.buyerId().equals("BUYER-B"))
                    .findFirst()
                    .orElseThrow();

            assertThat(summary.uniqueBuyerCount()).isEqualTo(2);
            assertThat(summary.totalProductsSold()).isEqualTo(7);
            assertThat(summary.totalRevenue()).isEqualByComparingTo("900000");
            assertThat(productX.totalQuantitySold()).isEqualTo(6);
            assertThat(productX.totalRevenue()).isEqualByComparingTo("600000");
            assertThat(buyerB.totalSpent()).isEqualByComparingTo("400000");
        }
    }

    @Test
    void removesOldWindowWithoutReturningItAfterCleanup() {
        try (RocksDbResource resource = RocksDbResource.open(tempDir.resolve("cleanup"))) {
            RocksDbRepository repository = new RocksDbRepository(resource, OBJECT_MAPPER);

            repository.storeIfAbsent(window("old"), event(
                    "ORD-OLD", "BUYER-OLD", "Old", "P-OLD", "Old", "100", 1));
            repository.storeIfAbsent(window("current"), event(
                    "ORD-CURRENT", "BUYER-CURRENT", "Current", "P-CURRENT", "Current", "100", 1));

            repository.deleteAllExcept("current");

            assertThat(repository.findSummary("old")).isEmpty();
            assertThat(repository.findBuyerAggregates("old")).isEmpty();
            assertThat(repository.findProductAggregates("old")).isEmpty();
            assertThat(repository.findSummary("current")).isPresent();
        }
    }

    @Test
    void survivesApplicationRestartInsideRetentionWindow() {
        Path databasePath = tempDir.resolve("restart");
        try (RocksDbResource firstResource = RocksDbResource.open(databasePath)) {
            RocksDbRepository firstRepository = new RocksDbRepository(firstResource, OBJECT_MAPPER);
            assertThat(firstRepository.storeIfAbsent(window("current"), event(
                    "ORD-1", "BUYER-1", "Buyer", "P-1", "Product", "100000", 2))).isTrue();
        }

        try (RocksDbResource restartedResource = RocksDbResource.open(databasePath)) {
            RocksDbRepository restartedRepository = new RocksDbRepository(restartedResource, OBJECT_MAPPER);

            SummaryAggregate summary = restartedRepository.findSummary("current").orElseThrow();
            assertThat(summary.uniqueBuyerCount()).isEqualTo(1);
            assertThat(summary.totalProductsSold()).isEqualTo(2);
            assertThat(summary.totalRevenue()).isEqualByComparingTo("200000");
        }
    }

    private static RetentionWindow window(String windowId) {
        return new RetentionWindow(
                RetentionMode.TEST_BLOCK,
                windowId,
                Instant.parse("2026-08-06T03:15:00Z"),
                Instant.parse("2026-08-06T03:20:00Z"),
                ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    private static PurchaseEvent event(
            String orderId,
            String buyerId,
            String buyerName,
            String productId,
            String productName,
            String unitPrice,
            int quantity) {
        return new PurchaseEvent(
                orderId,
                buyerId,
                buyerName,
                productId,
                productName,
                new BigDecimal(unitPrice),
                quantity,
                Instant.parse("2026-08-06T03:16:00Z"));
    }
}
