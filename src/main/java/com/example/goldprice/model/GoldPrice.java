package com.example.goldprice.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "gold_prices")
public class GoldPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String name;

    @NotBlank
    @Column(nullable = false)
    private String brand;

    @NotNull
    @DecimalMin(value = "0", inclusive = true)
    @Column(name = "buy_price", nullable = false, precision = 19, scale = 0)
    private BigDecimal buyPrice;

    @NotNull
    @DecimalMin(value = "0", inclusive = true)
    @Column(name = "sell_price", nullable = false, precision = 19, scale = 0)
    private BigDecimal sellPrice;

    @NotBlank
    @Column(nullable = false)
    private String currency;

    @NotBlank
    @Column(name = "weight_unit", nullable = false)
    private String weightUnit;

    @NotNull
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public GoldPrice() {
    }

    public GoldPrice(
            String name,
            String brand,
            BigDecimal buyPrice,
            BigDecimal sellPrice,
            String currency,
            String weightUnit,
            LocalDateTime updatedAt) {
        this(null, name, brand, buyPrice, sellPrice, currency, weightUnit, updatedAt);
    }

    public GoldPrice(
            Long id,
            String name,
            String brand,
            BigDecimal buyPrice,
            BigDecimal sellPrice,
            String currency,
            String weightUnit,
            LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.brand = brand;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.currency = currency;
        this.weightUnit = weightUnit;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public BigDecimal getBuyPrice() {
        return buyPrice;
    }

    public void setBuyPrice(BigDecimal buyPrice) {
        this.buyPrice = buyPrice;
    }

    public BigDecimal getSellPrice() {
        return sellPrice;
    }

    public void setSellPrice(BigDecimal sellPrice) {
        this.sellPrice = sellPrice;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getWeightUnit() {
        return weightUnit;
    }

    public void setWeightUnit(String weightUnit) {
        this.weightUnit = weightUnit;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
