package com.example.goldprice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.rocksdb")
public record RocksDbProperties(String path) {

    public RocksDbProperties {
        path = path == null || path.isBlank() ? "./data/purchase-analytics-rocksdb" : path;
    }
}
