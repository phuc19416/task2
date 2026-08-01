package com.example.goldprice.mapper;

import com.example.goldprice.dto.GoldPriceResponse;
import com.example.goldprice.model.GoldPrice;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class GoldPriceMapper {

    public GoldPriceResponse toResponse(GoldPrice goldPrice) {
        return new GoldPriceResponse(
                goldPrice.getName(),
                goldPrice.getBrand(),
                goldPrice.getBuyPrice(),
                goldPrice.getSellPrice(),
                goldPrice.getCurrency(),
                goldPrice.getWeightUnit(),
                goldPrice.getUpdatedAt());
    }

    public List<GoldPriceResponse> toResponseList(List<GoldPrice> goldPrices) {
        return goldPrices.stream()
                .map(this::toResponse)
                .toList();
    }
}
