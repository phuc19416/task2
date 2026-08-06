package com.example.goldprice.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.goldprice.config.AppTimeProperties;
import com.example.goldprice.dto.SummaryResponse;
import com.example.goldprice.dto.TopBuyerResponse;
import com.example.goldprice.dto.TopProductResponse;
import com.example.goldprice.exception.GlobalExceptionHandler;
import com.example.goldprice.service.AnalyticsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(AnalyticsController.class)
@Import(GlobalExceptionHandler.class)
class AnalyticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AnalyticsService analyticsService;

    @MockBean
    private Clock clock;

    @MockBean
    private AppTimeProperties appTimeProperties;

    @BeforeEach
    void setUpTime() {
        when(clock.instant()).thenReturn(Instant.parse("2026-08-06T03:20:00Z"));
        when(appTimeProperties.zoneId()).thenReturn(ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    @Test
    void summaryUsesPublicContractAndDoesNotExposeRocksDbKeys() throws Exception {
        when(analyticsService.getSummary()).thenReturn(new SummaryResponse(
                "TEST_BLOCK",
                "2026-08-06T10:15:00+07:00",
                OffsetDateTime.parse("2026-08-06T10:15:00+07:00"),
                OffsetDateTime.parse("2026-08-06T10:20:00+07:00"),
                3,
                8,
                new BigDecimal("156500000"),
                "VND"));

        MvcResult result = mockMvc.perform(get("/api/analytics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windowType").value("TEST_BLOCK"))
                .andExpect(jsonPath("$.uniqueBuyerCount").value(3))
                .andExpect(jsonPath("$.totalProductsSold").value(8))
                .andExpect(jsonPath("$.totalRevenue").value(156500000))
                .andExpect(jsonPath("$.currency").value("VND"))
                .andExpect(jsonPath("$.eventKey").doesNotExist())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertThat(fieldNames(body)).containsExactly(
                "windowType", "windowId", "windowStart", "windowEnd",
                "uniqueBuyerCount", "totalProductsSold", "totalRevenue", "currency");
    }

    @Test
    void topEndpointsReturnEmptyListsAndUseDefaultLimit() throws Exception {
        when(analyticsService.getTopProducts(5)).thenReturn(List.of());
        when(analyticsService.getTopBuyers(5)).thenReturn(List.of());

        mockMvc.perform(get("/api/analytics/top-products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/analytics/top-buyers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(analyticsService).getTopProducts(5);
        verify(analyticsService).getTopBuyers(5);
    }

    @Test
    void emptyWindowSummaryReturnsZerosWithHttp200() throws Exception {
        when(analyticsService.getSummary()).thenReturn(new SummaryResponse(
                "DAY",
                "2026-08-06",
                OffsetDateTime.parse("2026-08-06T00:00:00+07:00"),
                OffsetDateTime.parse("2026-08-07T00:00:00+07:00"),
                0,
                0,
                BigDecimal.ZERO,
                "VND"));

        mockMvc.perform(get("/api/analytics/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uniqueBuyerCount").value(0))
                .andExpect(jsonPath("$.totalProductsSold").value(0))
                .andExpect(jsonPath("$.totalRevenue").value(0))
                .andExpect(jsonPath("$.currency").value("VND"));
    }

    @Test
    void topEndpointsReturnSuccessDataForValidCustomLimit() throws Exception {
        when(analyticsService.getTopProducts(1)).thenReturn(List.of(new TopProductResponse(
                "P-X", "X", 6, new BigDecimal("600000"), "VND")));
        when(analyticsService.getTopBuyers(1)).thenReturn(List.of(new TopBuyerResponse(
                "BUYER-B", "B", new BigDecimal("400000"), 4, "VND")));

        mockMvc.perform(get("/api/analytics/top-products").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productId").value("P-X"))
                .andExpect(jsonPath("$[0].totalQuantitySold").value(6));
        mockMvc.perform(get("/api/analytics/top-buyers").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].buyerId").value("BUYER-B"))
                .andExpect(jsonPath("$[0].totalSpent").value(400000));
    }

    @Test
    void invalidLimitReturnsExactBadRequestContract() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/analytics/top-products").param("limit", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value("limit phải nằm trong khoảng từ 1 đến 100"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertThat(fieldNames(body)).containsExactly("error", "message", "timestamp");
        assertThat(OffsetDateTime.parse(body.get("timestamp").asText()).getOffset().getTotalSeconds())
                .isEqualTo(7 * 60 * 60);
    }

    private List<String> fieldNames(JsonNode node) {
        List<String> names = new ArrayList<>();
        Iterator<String> iterator = node.fieldNames();
        iterator.forEachRemaining(names::add);
        return names;
    }
}
