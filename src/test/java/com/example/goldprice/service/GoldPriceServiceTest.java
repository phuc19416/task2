package com.example.goldprice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.example.goldprice.dto.GoldPriceResponse;
import com.example.goldprice.exception.GoldPriceNotFoundException;
import com.example.goldprice.mapper.GoldPriceMapper;
import com.example.goldprice.model.GoldPrice;
import com.example.goldprice.repository.GoldPriceRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GoldPriceServiceTest {

    private static final LocalDate DATE = LocalDate.of(2026, 7, 2);
    private static final LocalDateTime START = DATE.atStartOfDay();
    private static final LocalDateTime END = DATE.plusDays(1).atStartOfDay();

    @Mock
    private GoldPriceRepository repository;

    @Mock
    private GoldPriceMapper mapper;

    @InjectMocks
    private GoldPriceService service;

    @Test
    void emptyDateQueryThrowsNotFoundBeforeMapperIsCalled() {
        when(repository
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(
                        START, END))
                .thenReturn(List.of());

        assertThatThrownBy(() -> service.getPricesByDate(DATE))
                .isInstanceOf(GoldPriceNotFoundException.class)
                .hasMessageContaining("2026-07-02");

        verify(repository)
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(
                        START, END);
        verifyNoInteractions(mapper);
    }

    @Test
    void dateQueryUsesHalfOpenDayRangeAndMapsRepositoryEntities() {
        List<GoldPrice> entities = List.of(entity("SJC", 0), entity("DOJI", 1));
        List<GoldPriceResponse> responses = List.of(response("SJC", 0), response("DOJI", 1));
        when(repository
                .findByUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAscBrandAsc(
                        START, END))
                .thenReturn(entities);
        when(mapper.toResponseList(entities)).thenReturn(responses);

        List<GoldPriceResponse> actual = service.getPricesByDate(DATE);

        assertThat(actual).isSameAs(responses);
        verify(mapper).toResponseList(entities);
    }

    @Test
    void brandQueryDelegatesBrandAndHalfOpenDayRangeThenMaps() {
        List<GoldPrice> entities = List.of(entity("SJC", 0), entity("SJC", 8));
        List<GoldPriceResponse> responses = List.of(response("SJC", 0), response("SJC", 8));
        when(repository
                .findByBrandIgnoreCaseAndUpdatedAtGreaterThanEqualAndUpdatedAtLessThanOrderByUpdatedAtAsc(
                        "sjc", START, END))
                .thenReturn(entities);
        when(mapper.toResponseList(entities)).thenReturn(responses);

        List<GoldPriceResponse> actual = service.getPricesByBrandAndDate("sjc", DATE);

        assertThat(actual).isSameAs(responses);
        verify(mapper).toResponseList(entities);
    }

    private GoldPrice entity(String brand, int hour) {
        return new GoldPrice(
                "Gold " + brand,
                brand,
                new BigDecimal("80000000"),
                new BigDecimal("82000000"),
                "VND",
                "lượng",
                DATE.atTime(hour, 0));
    }

    private GoldPriceResponse response(String brand, int hour) {
        return new GoldPriceResponse(
                "Gold " + brand,
                brand,
                new BigDecimal("80000000"),
                new BigDecimal("82000000"),
                "VND",
                "lượng",
                DATE.atTime(hour, 0));
    }
}
