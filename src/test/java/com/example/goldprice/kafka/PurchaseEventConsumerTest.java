package com.example.goldprice.kafka;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.service.PurchaseStorageService;
import com.example.goldprice.service.StorageResult;
import com.example.goldprice.validation.PurchaseEventValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PurchaseEventConsumerTest {

    @Test
    void sendsOnlyValidJsonEventsToStorage() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        PurchaseStorageService storageService = mock(PurchaseStorageService.class);
        PurchaseEventConsumer consumer = new PurchaseEventConsumer(
                objectMapper,
                new PurchaseEventValidator(),
                storageService);
        PurchaseEvent event = new PurchaseEvent(
                "ORD-1", "B", "Buyer", "P", "Product", new BigDecimal("100"), 1,
                Instant.parse("2026-08-06T03:16:00Z"));
        when(storageService.store(event)).thenReturn(StorageResult.STORED);

        consumer.consume(objectMapper.writeValueAsString(event));

        verify(storageService).store(event);
    }

    @Test
    void ignoresMalformedInvalidAndJsonNullWithoutKillingListener() {
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        PurchaseStorageService storageService = mock(PurchaseStorageService.class);
        PurchaseEventConsumer consumer = new PurchaseEventConsumer(
                objectMapper,
                new PurchaseEventValidator(),
                storageService);

        consumer.consume("{not-json");
        consumer.consume("{\"orderId\":\"ORD-1\",\"buyerId\":\"B\",\"buyerName\":\"Buyer\","
                + "\"productId\":\"P\",\"productName\":\"Product\",\"unitPrice\":0,\"quantity\":1,"
                + "\"purchasedAt\":\"2026-08-06T10:16:00+07:00\"}");
        consumer.consume("null");

        verify(storageService, never()).store(any());
    }
}
