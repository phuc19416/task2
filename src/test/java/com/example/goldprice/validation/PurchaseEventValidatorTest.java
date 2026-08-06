package com.example.goldprice.validation;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.goldprice.model.PurchaseEvent;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class PurchaseEventValidatorTest {

    private final PurchaseEventValidator validator = new PurchaseEventValidator();

    @Test
    void acceptsACompleteValidEvent() {
        ValidationResult result = validator.validate(validEvent());

        assertThat(result.isValid()).isTrue();
        assertThat(result.violations()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("invalidEvents")
    void rejectsInvalidRequiredFieldsAndNumbers(PurchaseEvent event, String expectedViolation) {
        ValidationResult result = validator.validate(event);

        assertThat(result.isValid()).isFalse();
        assertThat(result.violations()).contains(expectedViolation);
    }

    @Test
    void calculatesTotalAmountWithBigDecimal() {
        assertThat(validEvent().totalAmount()).isEqualByComparingTo("200000");
    }

    private static Stream<Arguments> invalidEvents() {
        return Stream.of(
                Arguments.of(withOrderId(" "), "orderId must not be blank"),
                Arguments.of(withBuyerId(" "), "buyerId must not be blank"),
                Arguments.of(withBuyerName(" "), "buyerName must not be blank"),
                Arguments.of(withProductId(" "), "productId must not be blank"),
                Arguments.of(withProductName(" "), "productName must not be blank"),
                Arguments.of(withUnitPrice(BigDecimal.ZERO), "unitPrice must be greater than 0"),
                Arguments.of(withUnitPrice(new BigDecimal("-1")), "unitPrice must be greater than 0"),
                Arguments.of(withQuantity(0), "quantity must be greater than 0"),
                Arguments.of(withQuantity(-1), "quantity must be greater than 0"),
                Arguments.of(withPurchasedAt(null), "purchasedAt must be present and include a timezone"));
    }

    private static PurchaseEvent validEvent() {
        return new PurchaseEvent(
                "ORD-1",
                "BUYER-1",
                "Buyer One",
                "PRODUCT-1",
                "Product One",
                new BigDecimal("100000"),
                2,
                Instant.parse("2026-08-06T03:15:00Z"));
    }

    private static PurchaseEvent withOrderId(String value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(value, event.buyerId(), event.buyerName(), event.productId(), event.productName(),
                event.unitPrice(), event.quantity(), event.purchasedAt());
    }

    private static PurchaseEvent withBuyerId(String value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), value, event.buyerName(), event.productId(), event.productName(),
                event.unitPrice(), event.quantity(), event.purchasedAt());
    }

    private static PurchaseEvent withBuyerName(String value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), event.buyerId(), value, event.productId(), event.productName(),
                event.unitPrice(), event.quantity(), event.purchasedAt());
    }

    private static PurchaseEvent withProductId(String value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), event.buyerId(), event.buyerName(), value, event.productName(),
                event.unitPrice(), event.quantity(), event.purchasedAt());
    }

    private static PurchaseEvent withProductName(String value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), event.buyerId(), event.buyerName(), event.productId(), value,
                event.unitPrice(), event.quantity(), event.purchasedAt());
    }

    private static PurchaseEvent withUnitPrice(BigDecimal value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), event.buyerId(), event.buyerName(), event.productId(),
                event.productName(), value, event.quantity(), event.purchasedAt());
    }

    private static PurchaseEvent withQuantity(Integer value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), event.buyerId(), event.buyerName(), event.productId(),
                event.productName(), event.unitPrice(), value, event.purchasedAt());
    }

    private static PurchaseEvent withPurchasedAt(Instant value) {
        PurchaseEvent event = validEvent();
        return new PurchaseEvent(event.orderId(), event.buyerId(), event.buyerName(), event.productId(),
                event.productName(), event.unitPrice(), event.quantity(), value);
    }
}
