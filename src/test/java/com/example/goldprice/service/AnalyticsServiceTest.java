package com.example.goldprice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.goldprice.dto.SummaryResponse;
import com.example.goldprice.dto.TopBuyerResponse;
import com.example.goldprice.dto.TopProductResponse;
import com.example.goldprice.model.BuyerAggregate;
import com.example.goldprice.model.ProductAggregate;
import com.example.goldprice.model.SummaryAggregate;
import com.example.goldprice.repository.RocksDbRepository;
import com.example.goldprice.retention.RetentionMode;
import com.example.goldprice.retention.RetentionPolicy;
import com.example.goldprice.retention.RetentionWindow;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AnalyticsServiceTest {

    private static final String WINDOW_ID = "2026-08-06T10:15:00+07:00";

    private RetentionPolicy retentionPolicy;
    private RocksDbRepository rocksDbRepository;
    private AnalyticsService analyticsService;

    @BeforeEach
    void setUp() {
        retentionPolicy = mock(RetentionPolicy.class);
        rocksDbRepository = mock(RocksDbRepository.class);
        when(retentionPolicy.currentWindow()).thenReturn(currentWindow());
        analyticsService = new AnalyticsService(retentionPolicy, rocksDbRepository);
    }

    @Test
    void returnsZeroSummaryWhenCurrentWindowHasNoData() {
        when(rocksDbRepository.findSummary(WINDOW_ID)).thenReturn(Optional.empty());

        SummaryResponse summary = analyticsService.getSummary();

        assertThat(summary.windowType()).isEqualTo("TEST_BLOCK");
        assertThat(summary.windowId()).isEqualTo(WINDOW_ID);
        assertThat(summary.uniqueBuyerCount()).isZero();
        assertThat(summary.totalProductsSold()).isZero();
        assertThat(summary.totalRevenue()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(summary.currency()).isEqualTo("VND");
        verify(rocksDbRepository).findSummary(WINDOW_ID);
    }

    @Test
    void calculatesOracleSummaryAndRanksFromAggregates() {
        when(rocksDbRepository.findSummary(WINDOW_ID)).thenReturn(Optional.of(
                new SummaryAggregate(2, 7, new BigDecimal("900000"))));
        when(rocksDbRepository.findProductAggregates(WINDOW_ID)).thenReturn(List.of(
                new ProductAggregate("P-Y", "Y", 1, new BigDecimal("300000")),
                new ProductAggregate("P-X", "X", 6, new BigDecimal("600000"))));
        when(rocksDbRepository.findBuyerAggregates(WINDOW_ID)).thenReturn(List.of(
                new BuyerAggregate("BUYER-A", "A", new BigDecimal("500000"), 3),
                new BuyerAggregate("BUYER-B", "B", new BigDecimal("400000"), 4)));

        SummaryResponse summary = analyticsService.getSummary();
        List<TopProductResponse> products = analyticsService.getTopProducts(5);
        List<TopBuyerResponse> buyers = analyticsService.getTopBuyers(5);

        assertThat(summary.uniqueBuyerCount()).isEqualTo(2);
        assertThat(summary.totalProductsSold()).isEqualTo(7);
        assertThat(summary.totalRevenue()).isEqualByComparingTo("900000");
        assertThat(products).extracting(TopProductResponse::productId).containsExactly("P-X", "P-Y");
        assertThat(products.getFirst().totalQuantitySold()).isEqualTo(6);
        assertThat(buyers).extracting(TopBuyerResponse::buyerId).containsExactly("BUYER-A", "BUYER-B");
        assertThat(buyers.get(1).totalSpent()).isEqualByComparingTo("400000");
    }

    @Test
    void appliesTieBreakersAndLimit() {
        when(rocksDbRepository.findProductAggregates(WINDOW_ID)).thenReturn(List.of(
                new ProductAggregate("P-B", "B", 2, new BigDecimal("200")),
                new ProductAggregate("P-A", "A", 2, new BigDecimal("200")),
                new ProductAggregate("P-C", "C", 1, new BigDecimal("100"))));
        when(rocksDbRepository.findBuyerAggregates(WINDOW_ID)).thenReturn(List.of(
                new BuyerAggregate("BUYER-B", "B", new BigDecimal("1000"), 1),
                new BuyerAggregate("BUYER-A", "A", new BigDecimal("1000"), 1),
                new BuyerAggregate("BUYER-C", "C", new BigDecimal("999"), 1)));

        List<TopProductResponse> products = analyticsService.getTopProducts(2);
        List<TopBuyerResponse> buyers = analyticsService.getTopBuyers(2);

        assertThat(products).extracting(TopProductResponse::productId).containsExactly("P-A", "P-B");
        assertThat(buyers).extracting(TopBuyerResponse::buyerId).containsExactly("BUYER-A", "BUYER-B");
    }

    @Test
    void returnsEmptyTopListsWhenNoAggregateKeysExist() {
        when(rocksDbRepository.findProductAggregates(WINDOW_ID)).thenReturn(List.of());
        when(rocksDbRepository.findBuyerAggregates(WINDOW_ID)).thenReturn(List.of());

        assertThat(analyticsService.getTopProducts(5)).isEmpty();
        assertThat(analyticsService.getTopBuyers(5)).isEmpty();
    }

    private RetentionWindow currentWindow() {
        return new RetentionWindow(
                RetentionMode.TEST_BLOCK,
                WINDOW_ID,
                Instant.parse("2026-08-06T03:15:00Z"),
                Instant.parse("2026-08-06T03:20:00Z"),
                ZoneId.of("Asia/Ho_Chi_Minh"));
    }
}
