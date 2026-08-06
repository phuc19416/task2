package com.example.goldprice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.example.goldprice.config.AppTimeProperties;
import com.example.goldprice.config.FakeDataProperties;
import com.example.goldprice.config.RocksDbProperties;
import com.example.goldprice.config.RetentionProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({
        AppTimeProperties.class,
        RetentionProperties.class,
        RocksDbProperties.class,
        FakeDataProperties.class
})
public class GoldPriceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GoldPriceApplication.class, args);
    }
}
