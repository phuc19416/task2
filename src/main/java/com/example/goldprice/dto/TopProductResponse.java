package com.example.goldprice.dto;

import java.math.BigDecimal;

public record TopProductResponse(
        String productId,
        String productName,
        long totalQuantitySold,
        BigDecimal totalRevenue,
        String currency) {
}
