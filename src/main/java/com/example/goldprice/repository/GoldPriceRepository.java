package com.example.goldprice.repository;

import com.example.goldprice.model.GoldPrice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface GoldPriceRepository extends JpaRepository<GoldPrice, Long> {

    List<GoldPrice> findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(
            LocalDateTime start,
            LocalDateTime end);

    List<GoldPrice> findByBrandIgnoreCaseAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAsc(
            String brand,
            LocalDateTime start,
            LocalDateTime end);
}
