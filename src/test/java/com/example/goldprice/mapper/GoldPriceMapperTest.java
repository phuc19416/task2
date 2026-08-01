package com.example.goldprice.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.goldprice.dto.GoldPriceResponse;
import com.example.goldprice.model.GoldPrice;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class GoldPriceMapperTest {

    private final GoldPriceMapper mapper = new GoldPriceMapper();

    @Test
    void knownEntityMapsToExactSevenFieldDtoWithoutInternalId() {
        GoldPrice entity = new GoldPrice(
                42L,
                "Vàng miếng SJC",
                "SJC",
                new BigDecimal("80000000"),
                new BigDecimal("82000000"),
                "VND",
                "lượng",
                LocalDateTime.of(2026, 7, 2, 0, 0));

        GoldPriceResponse response = mapper.toResponse(entity);

        assertThat(response.getName()).isEqualTo("Vàng miếng SJC");
        assertThat(response.getBrand()).isEqualTo("SJC");
        assertThat(response.getBuyPrice()).isEqualByComparingTo("80000000");
        assertThat(response.getSellPrice()).isEqualByComparingTo("82000000");
        assertThat(response.getCurrency()).isEqualTo("VND");
        assertThat(response.getWeightUnit()).isEqualTo("lượng");
        assertThat(response.getUpdatedAt()).isEqualTo(LocalDateTime.of(2026, 7, 2, 0, 0));
        assertThat(Arrays.stream(GoldPriceResponse.class.getDeclaredFields())
                        .filter(field -> !field.isSynthetic())
                        .filter(field -> !Modifier.isStatic(field.getModifiers()))
                        .map(Field::getName))
                .containsExactly(
                        "name", "brand", "buyPrice", "sellPrice",
                        "currency", "weightUnit", "updatedAt")
                .doesNotContain("id");
    }
}
