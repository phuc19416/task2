package com.example.goldprice.model;

import java.math.BigDecimal;

public record BuyerAggregate(
        String buyerId,
        String buyerName,
        BigDecimal totalSpent,
        long totalProductsBought) {

    public BuyerAggregate add(PurchaseEvent event) {
        return new BuyerAggregate(
                buyerId,
                buyerName,
                totalSpent.add(event.totalAmount()),
                totalProductsBought + event.quantity());
    }
}
