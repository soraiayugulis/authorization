package com.authorizer.domain.validation;

import java.math.BigDecimal;

public class TransactionAmountValidator {

    private static final BigDecimal MIN_AMOUNT = new BigDecimal("0.01");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("10000.00");

    public ValidationResult validate(BigDecimal amount) {
        if (amount.compareTo(MIN_AMOUNT) < 0) {
            return ValidationResult.invalid("INVALID_AMOUNT");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            return ValidationResult.invalid("AMOUNT_EXCEEDED");
        }
        return ValidationResult.valid();
    }
}
