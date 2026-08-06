package com.example.goldprice.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RetentionCleanupScheduler {

    private final PurchaseStorageService purchaseStorageService;

    public RetentionCleanupScheduler(PurchaseStorageService purchaseStorageService) {
        this.purchaseStorageService = purchaseStorageService;
    }

    @Scheduled(fixedDelayString = "${app.retention.cleanup-interval-ms:60000}")
    public void cleanupExpiredWindows() {
        purchaseStorageService.cleanupExpiredWindows();
    }
}
