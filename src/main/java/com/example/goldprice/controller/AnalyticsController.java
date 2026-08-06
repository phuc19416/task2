package com.example.goldprice.controller;

import com.example.goldprice.dto.SummaryResponse;
import com.example.goldprice.dto.TopBuyerResponse;
import com.example.goldprice.dto.TopProductResponse;
import com.example.goldprice.service.AnalyticsService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private static final String LIMIT_MESSAGE = "limit phải nằm trong khoảng từ 1 đến 100";

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public SummaryResponse getSummary() {
        return analyticsService.getSummary();
    }

    @GetMapping("/top-products")
    public List<TopProductResponse> getTopProducts(
            @RequestParam(defaultValue = "5")
            @Min(value = 1, message = LIMIT_MESSAGE)
            @Max(value = 100, message = LIMIT_MESSAGE)
            int limit) {
        return analyticsService.getTopProducts(limit);
    }

    @GetMapping("/top-buyers")
    public List<TopBuyerResponse> getTopBuyers(
            @RequestParam(defaultValue = "5")
            @Min(value = 1, message = LIMIT_MESSAGE)
            @Max(value = 100, message = LIMIT_MESSAGE)
            int limit) {
        return analyticsService.getTopBuyers(limit);
    }
}
