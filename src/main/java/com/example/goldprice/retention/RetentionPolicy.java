package com.example.goldprice.retention;

import java.time.Instant;

public interface RetentionPolicy {

    RetentionWindow currentWindow();

    default boolean accepts(Instant purchasedAt) {
        return currentWindow().contains(purchasedAt);
    }
}
