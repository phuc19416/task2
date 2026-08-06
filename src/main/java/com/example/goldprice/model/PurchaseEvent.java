package com.example.goldprice.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PurchaseEvent(
        String orderId,
        String buyerId,
        String buyerName,
        String productId,
        String productName,
        BigDecimal unitPrice,
        Integer quantity,
        Instant purchasedAt) {

    public BigDecimal totalAmount() {
        if (unitPrice == null || quantity == null) {
            return BigDecimal.ZERO;
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }
}
