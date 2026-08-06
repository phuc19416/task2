package com.example.goldprice.model;

import java.math.BigDecimal;

public record SummaryAggregate(
        long uniqueBuyerCount,
        long totalProductsSold,
        BigDecimal totalRevenue) {

    public static SummaryAggregate empty() {
        return new SummaryAggregate(0, 0, BigDecimal.ZERO);
    }

    public SummaryAggregate add(PurchaseEvent event, boolean firstPurchaseForBuyer) {
        return new SummaryAggregate(
                uniqueBuyerCount + (firstPurchaseForBuyer ? 1 : 0),
                totalProductsSold + event.quantity(),
                totalRevenue.add(event.totalAmount()));
    }
}
