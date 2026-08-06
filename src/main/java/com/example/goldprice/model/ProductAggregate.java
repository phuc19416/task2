package com.example.goldprice.model;

import java.math.BigDecimal;

public record ProductAggregate(
        String productId,
        String productName,
        long totalQuantitySold,
        BigDecimal totalRevenue) {

    public ProductAggregate add(PurchaseEvent event) {
        return new ProductAggregate(
                productId,
                productName,
                totalQuantitySold + event.quantity(),
                totalRevenue.add(event.totalAmount()));
    }
}
