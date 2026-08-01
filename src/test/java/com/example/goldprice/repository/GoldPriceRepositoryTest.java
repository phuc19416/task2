package com.example.goldprice.repository;

import com.example.goldprice.model.GoldPrice;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class GoldPriceRepositoryTest {

    private static final LocalDate SEED_DATE = LocalDate.of(2026, 7, 2);

    @Autowired
    private GoldPriceRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    void dateRangeQueryUsesInclusiveStartAndExclusiveEnd() {
        LocalDateTime start = SEED_DATE.atStartOfDay();
        LocalDateTime end = SEED_DATE.plusDays(1).atStartOfDay();
        GoldPrice justBeforeStart = goldPriceAt(start.minusSeconds(1));
        GoldPrice exactlyAtEnd = goldPriceAt(end);
        entityManager.persist(justBeforeStart);
        entityManager.persist(exactlyAtEnd);
        entityManager.flush();
        entityManager.clear();

        List<GoldPrice> result = repository
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(start, end);

        assertThat(result).hasSize(15);
        assertThat(result)
                .extracting(GoldPrice::getUpdatedAt)
                .allMatch(updatedAt -> !updatedAt.isBefore(start) && updatedAt.isBefore(end))
                .contains(start)
                .doesNotContain(justBeforeStart.getUpdatedAt(), exactlyAtEnd.getUpdatedAt());
    }

    @Test
    void databaseContainsExactlyTheRequiredFifteenSeedRecords() {
        LocalDateTime start = SEED_DATE.atStartOfDay();
        LocalDateTime end = SEED_DATE.plusDays(1).atStartOfDay();

        List<GoldPrice> result = repository
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(start, end);

        assertThat(repository.count()).isEqualTo(15);
        assertThat(result).hasSize(15);
        assertThat(result)
                .extracting(price -> price.getUpdatedAt().getHour())
                .containsExactlyElementsOf(IntStream.rangeClosed(0, 14).boxed().toList());
        assertThat(result).allSatisfy(price -> {
            assertThat(price.getUpdatedAt().toLocalDate()).isEqualTo(SEED_DATE);
            assertThat(price.getUpdatedAt().getMinute()).isZero();
            assertThat(price.getUpdatedAt().getSecond()).isZero();
            assertThat(price.getCurrency()).isEqualTo("VND");
            assertThat(price.getWeightUnit()).isEqualTo("lượng");
            assertThat(price.getBuyPrice()).isPositive();
            assertThat(price.getSellPrice()).isGreaterThanOrEqualTo(price.getBuyPrice());
        });
        assertThat(result).filteredOn(price -> "SJC".equals(price.getBrand())).hasSize(2);
        assertThat(result.getFirst()).satisfies(price -> {
            assertThat(price.getName()).isEqualTo("Vàng miếng SJC");
            assertThat(price.getBrand()).isEqualTo("SJC");
            assertThat(price.getBuyPrice()).isEqualByComparingTo(new BigDecimal("80000000"));
            assertThat(price.getSellPrice()).isEqualByComparingTo(new BigDecimal("82000000"));
            assertThat(price.getUpdatedAt()).isEqualTo(start);
        });
    }

    @Test
    void brandQueryIgnoresCaseAndKeepsTheHalfOpenDateRange() {
        LocalDateTime start = SEED_DATE.atStartOfDay();
        LocalDateTime end = SEED_DATE.plusDays(1).atStartOfDay();
        entityManager.persist(goldPriceAt(start.minusSeconds(1), "SJC"));
        entityManager.persist(goldPriceAt(end, "SJC"));
        entityManager.flush();
        entityManager.clear();

        List<GoldPrice> result = repository
                .findByBrandIgnoreCaseAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAsc(
                        "sjc", start, end);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(GoldPrice::getBrand).containsOnly("SJC");
        assertThat(result).extracting(GoldPrice::getUpdatedAt)
                .containsExactly(start, start.plusHours(8));
    }

    @Test
    void dateQueryUsesBrandAsAscendingTieBreakerForEqualTimestamps() {
        LocalDateTime tiedTimestamp = SEED_DATE.atTime(0, 30);
        entityManager.persist(goldPriceAt(tiedTimestamp, "ZBRAND"));
        entityManager.persist(goldPriceAt(tiedTimestamp, "ABRAND"));
        entityManager.flush();
        entityManager.clear();

        List<GoldPrice> result = repository
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(
                        SEED_DATE.atStartOfDay(), SEED_DATE.plusDays(1).atStartOfDay());

        assertThat(result)
                .filteredOn(price -> price.getUpdatedAt().equals(tiedTimestamp))
                .extracting(GoldPrice::getBrand)
                .containsExactly("ABRAND", "ZBRAND");
    }

    private GoldPrice goldPriceAt(LocalDateTime updatedAt) {
        return goldPriceAt(updatedAt, "BOUNDARY");
    }

    private GoldPrice goldPriceAt(LocalDateTime updatedAt, String brand) {
        GoldPrice price = new GoldPrice();
        price.setName("Boundary test record");
        price.setBrand(brand);
        price.setBuyPrice(new BigDecimal("1"));
        price.setSellPrice(new BigDecimal("2"));
        price.setCurrency("VND");
        price.setWeightUnit("lượng");
        price.setUpdatedAt(updatedAt);
        return price;
    }
}
