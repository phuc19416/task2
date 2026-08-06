package com.example.goldprice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.repository.RocksDbRepository;
import com.example.goldprice.retention.RetentionMode;
import com.example.goldprice.retention.RetentionPolicy;
import com.example.goldprice.retention.RetentionWindow;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class PurchaseStorageServiceTest {

    @Test
    void storesOnlyEventsInsideCurrentWindowAndTreatsDuplicatesAsNoOp() {
        RetentionPolicy policy = mock(RetentionPolicy.class);
        RocksDbRepository repository = mock(RocksDbRepository.class);
        RetentionWindow window = window();
        when(policy.currentWindow()).thenReturn(window);
        when(repository.storeIfAbsent(window, currentEvent("ORD-1"))).thenReturn(true);
        when(repository.storeIfAbsent(window, currentEvent("ORD-2"))).thenReturn(false);
        PurchaseStorageService service = new PurchaseStorageService(policy, repository);

        assertThat(service.store(currentEvent("ORD-1"))).isEqualTo(StorageResult.STORED);
        assertThat(service.store(currentEvent("ORD-2"))).isEqualTo(StorageResult.DUPLICATE);

        verify(repository, times(2)).deleteAllExcept(window.windowId());
        verify(repository).storeIfAbsent(window, currentEvent("ORD-1"));
        verify(repository).storeIfAbsent(window, currentEvent("ORD-2"));
    }

    @Test
    void rejectsExpiredEventWithoutTouchingRepository() {
        RetentionPolicy policy = mock(RetentionPolicy.class);
        RocksDbRepository repository = mock(RocksDbRepository.class);
        when(policy.currentWindow()).thenReturn(window());
        PurchaseStorageService service = new PurchaseStorageService(policy, repository);

        PurchaseEvent oldEvent = new PurchaseEvent(
                "ORD-OLD", "B", "Buyer", "P", "Product", new BigDecimal("100"), 1,
                Instant.parse("2026-08-06T03:14:59Z"));

        assertThat(service.store(oldEvent)).isEqualTo(StorageResult.OUTSIDE_CURRENT_WINDOW);
        verify(repository, never()).deleteAllExcept(any());
        verify(repository, never()).storeIfAbsent(any(), any());
    }

    @Test
    void cleanupUsesOnlyTheCurrentWindowId() {
        RetentionPolicy policy = mock(RetentionPolicy.class);
        RocksDbRepository repository = mock(RocksDbRepository.class);
        when(policy.currentWindow()).thenReturn(window());
        PurchaseStorageService service = new PurchaseStorageService(policy, repository);

        service.cleanupExpiredWindows();

        verify(repository).deleteAllExcept(window().windowId());
    }

    private static RetentionWindow window() {
        return new RetentionWindow(
                RetentionMode.TEST_BLOCK,
                "current",
                Instant.parse("2026-08-06T03:15:00Z"),
                Instant.parse("2026-08-06T03:20:00Z"),
                ZoneId.of("Asia/Ho_Chi_Minh"));
    }

    private static PurchaseEvent currentEvent(String orderId) {
        return new PurchaseEvent(
                orderId, "B", "Buyer", "P", "Product", new BigDecimal("100"), 1,
                Instant.parse("2026-08-06T03:15:00Z"));
    }
}
