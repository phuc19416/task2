package com.example.goldprice.validation;

import java.util.List;

public record ValidationResult(List<String> violations) {

    public ValidationResult {
        violations = List.copyOf(violations);
    }

    public boolean isValid() {
        return violations.isEmpty();
    }
}
