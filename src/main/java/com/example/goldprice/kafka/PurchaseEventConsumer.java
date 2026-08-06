package com.example.goldprice.kafka;

import com.example.goldprice.config.KafkaConfig;
import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.service.PurchaseStorageService;
import com.example.goldprice.service.StorageResult;
import com.example.goldprice.validation.PurchaseEventValidator;
import com.example.goldprice.validation.ValidationResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PurchaseEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(PurchaseEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final PurchaseEventValidator purchaseEventValidator;
    private final PurchaseStorageService purchaseStorageService;

    public PurchaseEventConsumer(
            ObjectMapper objectMapper,
            PurchaseEventValidator purchaseEventValidator,
            PurchaseStorageService purchaseStorageService) {
        this.objectMapper = objectMapper;
        this.purchaseEventValidator = purchaseEventValidator;
        this.purchaseStorageService = purchaseStorageService;
    }

    @KafkaListener(
            topics = KafkaConfig.PURCHASE_EVENTS_TOPIC,
            groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        final PurchaseEvent event;
        try {
            event = objectMapper.readValue(payload, PurchaseEvent.class);
        } catch (JsonProcessingException exception) {
            LOGGER.warn("Rejected malformed purchase event: {}", exception.getOriginalMessage());
            return;
        }

        ValidationResult validationResult = purchaseEventValidator.validate(event);
        if (!validationResult.isValid()) {
            LOGGER.warn(
                    "Rejected invalid purchase event orderId={}: {}",
                    event == null ? "<unknown>" : event.orderId(),
                    String.join("; ", validationResult.violations()));
            return;
        }

        StorageResult storageResult = purchaseStorageService.store(event);
        if (storageResult == StorageResult.DUPLICATE) {
            LOGGER.info("Ignored duplicate purchase event orderId={}", event.orderId());
        } else if (storageResult == StorageResult.OUTSIDE_CURRENT_WINDOW) {
            LOGGER.warn("Ignored expired purchase event orderId={}", event.orderId());
        }
    }
}
