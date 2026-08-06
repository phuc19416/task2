package com.example.goldprice.repository;

public class RocksDbStorageException extends RuntimeException {

    public RocksDbStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
