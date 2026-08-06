package com.example.goldprice.config;

import java.nio.file.Path;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RocksDbConfig {

    @Bean(destroyMethod = "close")
    RocksDbResource rocksDbResource(RocksDbProperties rocksDbProperties) {
        return RocksDbResource.open(Path.of(rocksDbProperties.path()));
    }
}
