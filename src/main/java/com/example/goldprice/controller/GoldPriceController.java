package com.example.goldprice.controller;

import com.example.goldprice.dto.GoldPriceResponse;
import com.example.goldprice.service.GoldPriceService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GoldPriceController {

    private static final String BRAND_PATTERN = "^[A-Za-z0-9_-]+$";

    private final GoldPriceService goldPriceService;

    public GoldPriceController(GoldPriceService goldPriceService) {
        this.goldPriceService = goldPriceService;
    }

    @GetMapping("/api/gold-prices")
    public List<GoldPriceResponse> getPricesByDate(
            @RequestParam("date") LocalDate date) {
        return goldPriceService.getPricesByDate(date);
    }

    @GetMapping("/api/gold-prices/{brand}")
    public List<GoldPriceResponse> getPricesByBrandAndDate(
            @PathVariable("brand")
            @NotBlank(message = "brand must not be blank")
            @Pattern(regexp = BRAND_PATTERN,
                    message = "brand may contain only letters, numbers, hyphens, or underscores")
            String brand,
            @RequestParam("date") LocalDate date) {
        return goldPriceService.getPricesByBrandAndDate(brand, date);
    }

    @GetMapping("/health")
    public ResponseEntity<Void> health() {
        return ResponseEntity.ok().build();
    }
}
