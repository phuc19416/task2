package com.example.goldprice.service;

import com.example.goldprice.dto.GoldPriceResponse;
import com.example.goldprice.exception.GoldPriceNotFoundException;
import com.example.goldprice.mapper.GoldPriceMapper;
import com.example.goldprice.model.GoldPrice;
import com.example.goldprice.repository.GoldPriceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class GoldPriceService {

    private final GoldPriceRepository repository;
    private final GoldPriceMapper mapper;

    public GoldPriceService(GoldPriceRepository repository, GoldPriceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<GoldPriceResponse> getPricesByDate(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        List<GoldPrice> goldPrices = repository
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(start, end);

        if (goldPrices.isEmpty()) {
            throw new GoldPriceNotFoundException("No gold prices found for date " + date);
        }

        return mapper.toResponseList(goldPrices);
    }

    public List<GoldPriceResponse> getPricesByBrandAndDate(String brand, LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        List<GoldPrice> goldPrices = repository
                .findByBrandIgnoreCaseAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAsc(
                        brand,
                        start,
                        end);

        if (goldPrices.isEmpty()) {
            throw new GoldPriceNotFoundException(
                    "No gold prices found for brand " + brand + " on date " + date);
        }

        return mapper.toResponseList(goldPrices);
    }
}
