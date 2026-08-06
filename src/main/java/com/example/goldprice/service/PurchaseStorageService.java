package com.example.goldprice.service;

import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.repository.RocksDbRepository;
import com.example.goldprice.retention.RetentionPolicy;
import com.example.goldprice.retention.RetentionWindow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PurchaseStorageService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PurchaseStorageService.class);

    private final RetentionPolicy retentionPolicy;
    private final RocksDbRepository rocksDbRepository;

    public PurchaseStorageService(
            RetentionPolicy retentionPolicy,
            RocksDbRepository rocksDbRepository) {
        this.retentionPolicy = retentionPolicy;
        this.rocksDbRepository = rocksDbRepository;
    }

    public StorageResult store(PurchaseEvent event) {
        RetentionWindow currentWindow = retentionPolicy.currentWindow();
        if (!currentWindow.contains(event.purchasedAt())) {
            LOGGER.warn(
                    "Rejected orderId={} because purchasedAt={} is outside current window {}",
                    event.orderId(),
                    event.purchasedAt(),
                    currentWindow.windowId());
            return StorageResult.OUTSIDE_CURRENT_WINDOW;
        }

        // A newly accepted event is also a deterministic opportunity to clear a
        // completed prior window even before the scheduler's next tick.
        rocksDbRepository.deleteAllExcept(currentWindow.windowId());
        return rocksDbRepository.storeIfAbsent(currentWindow, event)
                ? StorageResult.STORED
                : StorageResult.DUPLICATE;
    }

    public void cleanupExpiredWindows() {
        rocksDbRepository.deleteAllExcept(retentionPolicy.currentWindow().windowId());
    }
}
