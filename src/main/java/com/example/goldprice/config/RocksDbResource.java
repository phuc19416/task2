package com.example.goldprice.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import org.rocksdb.Options;
import org.rocksdb.RocksDB;
import org.rocksdb.RocksDBException;

/**
 * Owns both the native database and its options. Closing this resource closes
 * them in the order required by RocksDB.
 */
public final class RocksDbResource implements AutoCloseable {

    private final Options options;
    private final RocksDB database;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    private RocksDbResource(Options options, RocksDB database) {
        this.options = options;
        this.database = database;
    }

    public static RocksDbResource open(Path path) {
        try {
            Files.createDirectories(path);
            RocksDB.loadLibrary();
            Options options = new Options().setCreateIfMissing(true);
            return new RocksDbResource(options, RocksDB.open(options, path.toAbsolutePath().toString()));
        } catch (IOException | RocksDBException exception) {
            throw new IllegalStateException("Cannot open RocksDB at " + path.toAbsolutePath(), exception);
        }
    }

    public RocksDB database() {
        return database;
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            database.close();
            options.close();
        }
    }
}
