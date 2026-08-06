package com.example.goldprice.validation;

import com.example.goldprice.model.PurchaseEvent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PurchaseEventValidator {

    public ValidationResult validate(PurchaseEvent event) {
        List<String> violations = new ArrayList<>();
        if (event == null) {
            violations.add("event must not be null");
            return new ValidationResult(violations);
        }
        requireText(event.orderId(), "orderId", violations);
        requireText(event.buyerId(), "buyerId", violations);
        requireText(event.buyerName(), "buyerName", violations);
        requireText(event.productId(), "productId", violations);
        requireText(event.productName(), "productName", violations);
        if (event.unitPrice() == null || event.unitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            violations.add("unitPrice must be greater than 0");
        }
        if (event.quantity() == null || event.quantity() <= 0) {
            violations.add("quantity must be greater than 0");
        }
        if (event.purchasedAt() == null) {
            violations.add("purchasedAt must be present and include a timezone");
        }
        return new ValidationResult(violations);
    }

    private void requireText(String value, String field, List<String> violations) {
        if (value == null || value.isBlank()) {
            violations.add(field + " must not be blank");
        }
    }
}
