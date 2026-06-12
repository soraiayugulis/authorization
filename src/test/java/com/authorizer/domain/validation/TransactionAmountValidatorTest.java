package com.authorizer.domain.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionAmountValidatorTest {

    private final TransactionAmountValidator validator = new TransactionAmountValidator();

    @Test
    @DisplayName("Valid amount passes validation")
    void shouldPassValidationForValidAmount() {
        assertThat(validator.validate(new BigDecimal("50.00")).isValid()).isTrue();
    }

    @Test
    @DisplayName("Amount <= 0 fails with INVALID_AMOUNT")
    void shouldFailForZeroOrNegativeAmount() {
        ValidationResult result = validator.validate(BigDecimal.ZERO);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getError()).isEqualTo("INVALID_AMOUNT");

        result = validator.validate(new BigDecimal("-1.00"));
        assertThat(result.isValid()).isFalse();
        assertThat(result.getError()).isEqualTo("INVALID_AMOUNT");
    }

    @Test
    @DisplayName("Amount > 10000 fails with AMOUNT_EXCEEDED")
    void shouldFailForAmountExceedingLimit() {
        ValidationResult result = validator.validate(new BigDecimal("10000.01"));

        assertThat(result.isValid()).isFalse();
        assertThat(result.getError()).isEqualTo("AMOUNT_EXCEEDED");
    }

    @Test
    @DisplayName("Amount exactly 0.01 passes")
    void shouldPassForMinimumAmount() {
        assertThat(validator.validate(new BigDecimal("0.01")).isValid()).isTrue();
    }

    @Test
    @DisplayName("Amount exactly 10000 passes")
    void shouldPassForMaximumAmount() {
        assertThat(validator.validate(new BigDecimal("10000.00")).isValid()).isTrue();
    }
}
