package com.example.goldprice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.goldprice.dto.GoldPriceResponse;
import com.example.goldprice.exception.GlobalExceptionHandler;
import com.example.goldprice.exception.GoldPriceNotFoundException;
import com.example.goldprice.service.GoldPriceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(GoldPriceController.class)
@Import(GlobalExceptionHandler.class)
class GoldPriceControllerTest {

    private static final LocalDate SEED_DATE = LocalDate.of(2026, 7, 2);
    private static final List<String> RESPONSE_FIELDS = List.of(
            "name", "brand", "buyPrice", "sellPrice",
            "currency", "weightUnit", "updatedAt");
    private static final List<String> ERROR_FIELDS = List.of("error", "message", "timestamp");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private GoldPriceService goldPriceService;

    @Test
    void validDateReturnsFifteenDtosWithExactPublicContract() throws Exception {
        List<GoldPriceResponse> responses = IntStream.rangeClosed(0, 14)
                .mapToObj(hour -> response(hour == 0 || hour == 8 ? "SJC" : "DOJI", hour))
                .toList();
        when(goldPriceService.getPricesByDate(SEED_DATE)).thenReturn(responses);

        MvcResult result = mockMvc.perform(get("/api/gold-prices")
                        .param("date", "2026-07-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(15)))
                .andExpect(jsonPath("$[0].name").value("Vàng miếng SJC"))
                .andExpect(jsonPath("$[0].brand").value("SJC"))
                .andExpect(jsonPath("$[0].buyPrice").value(80000000))
                .andExpect(jsonPath("$[0].sellPrice").value(82000000))
                .andExpect(jsonPath("$[0].currency").value("VND"))
                .andExpect(jsonPath("$[0].weightUnit").value("lượng"))
                .andExpect(jsonPath("$[0].updatedAt").value("2026-07-02T00:00:00"))
                .andExpect(jsonPath("$[0].id").doesNotExist())
                .andReturn();

        JsonNode first = objectMapper.readTree(result.getResponse().getContentAsByteArray()).get(0);
        assertThat(fieldNames(first)).containsExactlyElementsOf(RESPONSE_FIELDS);
    }

    @Test
    void lowercaseBrandReturnsTwoOrderedSjcDtos() throws Exception {
        when(goldPriceService.getPricesByBrandAndDate("sjc", SEED_DATE))
                .thenReturn(List.of(response("SJC", 0), response("SJC", 8)));

        MvcResult result = mockMvc.perform(get("/api/gold-prices/sjc")
                        .param("date", "2026-07-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].brand").value("SJC"))
                .andExpect(jsonPath("$[1].brand").value("SJC"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertThat(body.get(0).get("updatedAt").asText()).isLessThan(
                body.get(1).get("updatedAt").asText());
    }

    @Test
    void dateWithoutDataReturnsNotFoundErrorContract() throws Exception {
        LocalDate missingDate = LocalDate.of(2026, 7, 3);
        when(goldPriceService.getPricesByDate(missingDate))
                .thenThrow(new GoldPriceNotFoundException("No gold prices found for date 2026-07-03"));

        MvcResult result = mockMvc.perform(get("/api/gold-prices")
                        .param("date", "2026-07-03"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();

        assertExactErrorFields(result);
    }

    @Test
    void missingDateReturnsBadRequestErrorContract() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/gold-prices"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();

        assertExactErrorFields(result);
    }

    @Test
    void malformedDateReturnsBadRequestErrorContract() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/gold-prices")
                        .param("date", "02-07-2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();

        assertExactErrorFields(result);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-07-02Z", "2026-7-2", "+002026-07-02"})
    void dateMustMatchExactFourDigitYearMonthDayFormat(String malformedDate) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/gold-prices")
                        .param("date", malformedDate))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();

        assertExactErrorFields(result);
    }

    @Test
    void invalidBrandReturnsBadRequestErrorContract() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/gold-prices/SJC!")
                        .param("date", "2026-07-02"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();

        assertExactErrorFields(result);
    }

    @Test
    void healthReturnsOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk());
    }

    private GoldPriceResponse response(String brand, int hour) {
        String name = hour == 0 ? "Vàng miếng SJC" : "Gold price " + hour;
        return new GoldPriceResponse(
                name,
                brand,
                new BigDecimal("80000000").subtract(BigDecimal.valueOf(hour * 100000L)),
                new BigDecimal("82000000").subtract(BigDecimal.valueOf(hour * 100000L)),
                "VND",
                "lượng",
                SEED_DATE.atTime(hour, 0));
    }

    private void assertExactErrorFields(MvcResult result) throws Exception {
        JsonNode error = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertThat(fieldNames(error)).containsExactlyElementsOf(ERROR_FIELDS);
    }

    private List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        Iterator<String> iterator = node.fieldNames();
        iterator.forEachRemaining(names::add);
        return names;
    }
}
