package com.example.goldprice.service;

import com.example.goldprice.dto.SummaryResponse;
import com.example.goldprice.dto.TopBuyerResponse;
import com.example.goldprice.dto.TopProductResponse;
import com.example.goldprice.model.BuyerAggregate;
import com.example.goldprice.model.ProductAggregate;
import com.example.goldprice.model.SummaryAggregate;
import com.example.goldprice.repository.RocksDbRepository;
import com.example.goldprice.retention.RetentionPolicy;
import com.example.goldprice.retention.RetentionWindow;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AnalyticsService {

    private static final String CURRENCY = "VND";

    private final RetentionPolicy retentionPolicy;
    private final RocksDbRepository rocksDbRepository;

    public AnalyticsService(
            RetentionPolicy retentionPolicy,
            RocksDbRepository rocksDbRepository) {
        this.retentionPolicy = retentionPolicy;
        this.rocksDbRepository = rocksDbRepository;
    }

    public SummaryResponse getSummary() {
        RetentionWindow window = retentionPolicy.currentWindow();
        SummaryAggregate aggregate = rocksDbRepository.findSummary(window.windowId())
                .orElse(SummaryAggregate.empty());
        return new SummaryResponse(
                window.type().name(),
                window.windowId(),
                window.startAtOffset(),
                window.endAtOffset(),
                aggregate.uniqueBuyerCount(),
                aggregate.totalProductsSold(),
                aggregate.totalRevenue(),
                CURRENCY);
    }

    public List<TopProductResponse> getTopProducts(int limit) {
        RetentionWindow window = retentionPolicy.currentWindow();
        return rocksDbRepository.findProductAggregates(window.windowId()).stream()
                .sorted(Comparator
                        .comparingLong(ProductAggregate::totalQuantitySold)
                        .reversed()
                        .thenComparing(ProductAggregate::productId))
                .limit(limit)
                .map(aggregate -> new TopProductResponse(
                        aggregate.productId(),
                        aggregate.productName(),
                        aggregate.totalQuantitySold(),
                        aggregate.totalRevenue(),
                        CURRENCY))
                .toList();
    }

    public List<TopBuyerResponse> getTopBuyers(int limit) {
        RetentionWindow window = retentionPolicy.currentWindow();
        return rocksDbRepository.findBuyerAggregates(window.windowId()).stream()
                .sorted(Comparator
                        .comparing(BuyerAggregate::totalSpent, Comparator.reverseOrder())
                        .thenComparing(BuyerAggregate::buyerId))
                .limit(limit)
                .map(aggregate -> new TopBuyerResponse(
                        aggregate.buyerId(),
                        aggregate.buyerName(),
                        aggregate.totalSpent(),
                        aggregate.totalProductsBought(),
                        CURRENCY))
                .toList();
    }
}
