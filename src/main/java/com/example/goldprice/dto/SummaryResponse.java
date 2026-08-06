package com.example.goldprice.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SummaryResponse(
        String windowType,
        String windowId,
        OffsetDateTime windowStart,
        OffsetDateTime windowEnd,
        long uniqueBuyerCount,
        long totalProductsSold,
        BigDecimal totalRevenue,
        String currency) {
}
