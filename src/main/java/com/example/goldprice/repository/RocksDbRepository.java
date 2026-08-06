package com.example.goldprice.repository;

import com.example.goldprice.config.RocksDbResource;
import com.example.goldprice.model.BuyerAggregate;
import com.example.goldprice.model.ProductAggregate;
import com.example.goldprice.model.PurchaseEvent;
import com.example.goldprice.model.SummaryAggregate;
import com.example.goldprice.model.WindowMetadata;
import com.example.goldprice.retention.RetentionWindow;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantLock;
import org.rocksdb.RocksDB;
import org.rocksdb.RocksDBException;
import org.rocksdb.RocksIterator;
import org.rocksdb.WriteBatch;
import org.rocksdb.WriteOptions;
import org.springframework.stereotype.Repository;

/**
 * The only component that reads and writes RocksDB keys. A single local lock
 * protects the duplicate check plus atomic WriteBatch because RocksDB itself
 * does not provide compare-and-put for arbitrary byte keys.
 */
@Repository
public class RocksDbRepository {

    private static final String EVENT_PREFIX = "event:";
    private static final String BUYER_PREFIX = "buyer:";
    private static final String PRODUCT_PREFIX = "product:";
    private static final String META_PREFIX = "meta:";
    private static final String SUMMARY_PREFIX = "summary:";

    private final RocksDB database;
    private final ObjectMapper objectMapper;
    private final ReentrantLock databaseLock = new ReentrantLock();

    public RocksDbRepository(RocksDbResource rocksDbResource, ObjectMapper objectMapper) {
        this.database = rocksDbResource.database();
        this.objectMapper = objectMapper;
    }

    /**
     * Persists the event and all derived aggregates in one native WriteBatch.
     *
     * @return false when the event orderId has already been accepted in this
     *         retention window; true when it was newly stored.
     */
    public boolean storeIfAbsent(RetentionWindow window, PurchaseEvent event) {
        Objects.requireNonNull(window, "window must not be null");
        Objects.requireNonNull(event, "event must not be null");

        databaseLock.lock();
        try {
            byte[] eventKey = bytes(eventKey(window.windowId(), event.orderId()));
            if (database.get(eventKey) != null) {
                return false;
            }

            BuyerAggregate currentBuyer = read(
                    database.get(bytes(buyerKey(window.windowId(), event.buyerId()))),
                    BuyerAggregate.class);
            ProductAggregate currentProduct = read(
                    database.get(bytes(productKey(window.windowId(), event.productId()))),
                    ProductAggregate.class);
            SummaryAggregate currentSummary = read(
                    database.get(bytes(summaryKey(window.windowId()))),
                    SummaryAggregate.class);

            boolean firstPurchaseForBuyer = currentBuyer == null;
            BuyerAggregate nextBuyer = (currentBuyer == null
                    ? new BuyerAggregate(event.buyerId(), event.buyerName(), BigDecimal.ZERO, 0)
                    : currentBuyer).add(event);
            ProductAggregate nextProduct = (currentProduct == null
                    ? new ProductAggregate(event.productId(), event.productName(), 0, BigDecimal.ZERO)
                    : currentProduct).add(event);
            SummaryAggregate nextSummary = (currentSummary == null
                    ? SummaryAggregate.empty()
                    : currentSummary).add(event, firstPurchaseForBuyer);

            // Serialize every value before starting the write so serialization
            // failures cannot leave a partially written batch.
            byte[] eventValue = write(event);
            byte[] buyerValue = write(nextBuyer);
            byte[] productValue = write(nextProduct);
            byte[] summaryValue = write(nextSummary);
            byte[] metadataValue = write(WindowMetadata.from(window));

            try (WriteBatch writeBatch = new WriteBatch(); WriteOptions writeOptions = new WriteOptions()) {
                writeBatch.put(eventKey, eventValue);
                writeBatch.put(bytes(buyerKey(window.windowId(), event.buyerId())), buyerValue);
                writeBatch.put(bytes(productKey(window.windowId(), event.productId())), productValue);
                writeBatch.put(bytes(summaryKey(window.windowId())), summaryValue);
                writeBatch.put(bytes(metadataKey(window.windowId())), metadataValue);
                database.write(writeOptions, writeBatch);
            }
            return true;
        } catch (RocksDBException exception) {
            throw new RocksDbStorageException("Failed to persist purchase event in RocksDB", exception);
        } finally {
            databaseLock.unlock();
        }
    }

    public Optional<SummaryAggregate> findSummary(String windowId) {
        databaseLock.lock();
        try {
            return Optional.ofNullable(read(database.get(bytes(summaryKey(windowId))), SummaryAggregate.class));
        } catch (RocksDBException exception) {
            throw new RocksDbStorageException("Failed to read summary from RocksDB", exception);
        } finally {
            databaseLock.unlock();
        }
    }

    public List<ProductAggregate> findProductAggregates(String windowId) {
        return scan(productPrefix(windowId), ProductAggregate.class);
    }

    public List<BuyerAggregate> findBuyerAggregates(String windowId) {
        return scan(buyerPrefix(windowId), BuyerAggregate.class);
    }

    /**
     * Removes every persisted window other than the active one. This scans only
     * metadata keys to identify stale windows, then deletes their known prefixes
     * in one WriteBatch per cleanup.
     */
    public void deleteAllExcept(String activeWindowId) {
        Objects.requireNonNull(activeWindowId, "activeWindowId must not be null");
        databaseLock.lock();
        try {
            List<String> staleWindowIds = new ArrayList<>();
            byte[] metaPrefix = bytes(META_PREFIX);
            try (RocksIterator iterator = database.newIterator()) {
                iterator.seek(metaPrefix);
                while (iterator.isValid() && startsWith(iterator.key(), metaPrefix)) {
                    String windowId = new String(iterator.key(), StandardCharsets.UTF_8)
                            .substring(META_PREFIX.length());
                    if (!activeWindowId.equals(windowId)) {
                        staleWindowIds.add(windowId);
                    }
                    iterator.next();
                }
                iterator.status();
            }

            if (staleWindowIds.isEmpty()) {
                return;
            }
            try (WriteBatch writeBatch = new WriteBatch(); WriteOptions writeOptions = new WriteOptions()) {
                for (String staleWindowId : staleWindowIds) {
                    addWindowDeletion(writeBatch, staleWindowId);
                }
                database.write(writeOptions, writeBatch);
            }
        } catch (RocksDBException exception) {
            throw new RocksDbStorageException("Failed to remove expired RocksDB windows", exception);
        } finally {
            databaseLock.unlock();
        }
    }

    public void deleteWindow(String windowId) {
        Objects.requireNonNull(windowId, "windowId must not be null");
        databaseLock.lock();
        try (WriteBatch writeBatch = new WriteBatch(); WriteOptions writeOptions = new WriteOptions()) {
            addWindowDeletion(writeBatch, windowId);
            database.write(writeOptions, writeBatch);
        } catch (RocksDBException exception) {
            throw new RocksDbStorageException("Failed to delete RocksDB window " + windowId, exception);
        } finally {
            databaseLock.unlock();
        }
    }

    private void addWindowDeletion(WriteBatch writeBatch, String windowId) throws RocksDBException {
        deletePrefix(writeBatch, eventPrefix(windowId));
        deletePrefix(writeBatch, buyerPrefix(windowId));
        deletePrefix(writeBatch, productPrefix(windowId));
        writeBatch.delete(bytes(summaryKey(windowId)));
        writeBatch.delete(bytes(metadataKey(windowId)));
    }

    private void deletePrefix(WriteBatch writeBatch, String prefix) throws RocksDBException {
        byte[] prefixBytes = bytes(prefix);
        try (RocksIterator iterator = database.newIterator()) {
            iterator.seek(prefixBytes);
            while (iterator.isValid() && startsWith(iterator.key(), prefixBytes)) {
                writeBatch.delete(iterator.key());
                iterator.next();
            }
            iterator.status();
        }
    }

    private <T> List<T> scan(String prefix, Class<T> type) {
        databaseLock.lock();
        try {
            byte[] prefixBytes = bytes(prefix);
            List<T> results = new ArrayList<>();
            try (RocksIterator iterator = database.newIterator()) {
                iterator.seek(prefixBytes);
                while (iterator.isValid() && startsWith(iterator.key(), prefixBytes)) {
                    results.add(read(iterator.value(), type));
                    iterator.next();
                }
                iterator.status();
            }
            return results;
        } catch (RocksDBException exception) {
            throw new RocksDbStorageException("Failed to scan RocksDB aggregate keys", exception);
        } finally {
            databaseLock.unlock();
        }
    }

    private <T> T read(byte[] value, Class<T> type) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.readValue(value, type);
        } catch (Exception exception) {
            throw new RocksDbStorageException("Failed to deserialize RocksDB value", exception);
        }
    }

    private byte[] write(Object value) {
        try {
            return objectMapper.writeValueAsBytes(value);
        } catch (JsonProcessingException exception) {
            throw new RocksDbStorageException("Failed to serialize RocksDB value", exception);
        }
    }

    private static boolean startsWith(byte[] bytes, byte[] prefix) {
        if (bytes.length < prefix.length) {
            return false;
        }
        for (int index = 0; index < prefix.length; index++) {
            if (bytes[index] != prefix[index]) {
                return false;
            }
        }
        return true;
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8);
    }

    private static String eventKey(String windowId, String orderId) {
        return eventPrefix(windowId) + orderId;
    }

    private static String eventPrefix(String windowId) {
        return EVENT_PREFIX + windowId + ":";
    }

    private static String buyerKey(String windowId, String buyerId) {
        return buyerPrefix(windowId) + buyerId;
    }

    private static String buyerPrefix(String windowId) {
        return BUYER_PREFIX + windowId + ":";
    }

    private static String productKey(String windowId, String productId) {
        return productPrefix(windowId) + productId;
    }

    private static String productPrefix(String windowId) {
        return PRODUCT_PREFIX + windowId + ":";
    }

    private static String summaryKey(String windowId) {
        return SUMMARY_PREFIX + windowId;
    }

    private static String metadataKey(String windowId) {
        return META_PREFIX + windowId;
    }
}
