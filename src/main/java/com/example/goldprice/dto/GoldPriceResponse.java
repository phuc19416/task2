package com.example.goldprice.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@JsonPropertyOrder({
        "name",
        "brand",
        "buyPrice",
        "sellPrice",
        "currency",
        "weightUnit",
        "updatedAt"
})
public final class GoldPriceResponse {

    private final String name;
    private final String brand;
    private final BigDecimal buyPrice;
    private final BigDecimal sellPrice;
    private final String currency;
    private final String weightUnit;
    private final LocalDateTime updatedAt;

    public GoldPriceResponse(
            String name,
            String brand,
            BigDecimal buyPrice,
            BigDecimal sellPrice,
            String currency,
            String weightUnit,
            LocalDateTime updatedAt) {
        this.name = name;
        this.brand = brand;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.currency = currency;
        this.weightUnit = weightUnit;
        this.updatedAt = updatedAt;
    }

    public String getName() {
        return name;
    }

    public String getBrand() {
        return brand;
    }

    public BigDecimal getBuyPrice() {
        return buyPrice;
    }

    public BigDecimal getSellPrice() {
        return sellPrice;
    }

    public String getCurrency() {
        return currency;
    }

    public String getWeightUnit() {
        return weightUnit;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof GoldPriceResponse that)) {
            return false;
        }
        return Objects.equals(name, that.name)
                && Objects.equals(brand, that.brand)
                && Objects.equals(buyPrice, that.buyPrice)
                && Objects.equals(sellPrice, that.sellPrice)
                && Objects.equals(currency, that.currency)
                && Objects.equals(weightUnit, that.weightUnit)
                && Objects.equals(updatedAt, that.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, brand, buyPrice, sellPrice, currency, weightUnit, updatedAt);
    }

    @Override
    public String toString() {
        return "GoldPriceResponse{" +
                "name='" + name + '\'' +
                ", brand='" + brand + '\'' +
                ", buyPrice=" + buyPrice +
                ", sellPrice=" + sellPrice +
                ", currency='" + currency + '\'' +
                ", weightUnit='" + weightUnit + '\'' +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
