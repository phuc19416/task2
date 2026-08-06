package com.example.goldprice.dto;

import java.math.BigDecimal;

public record TopBuyerResponse(
        String buyerId,
        String buyerName,
        BigDecimal totalSpent,
        long totalProductsBought,
        String currency) {
}
