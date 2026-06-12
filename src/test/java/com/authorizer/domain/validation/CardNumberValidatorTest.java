package com.authorizer.domain.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

class CardNumberValidatorTest {

    private final CardNumberValidator validator = new CardNumberValidator();

    @Test
    @DisplayName("Valid 16-digit card number passes validation")
    void shouldPassValidationForValidCardNumber() {
        assertThat(validator.validate("1234567890123456")).isTrue();
    }

    @Test
    @DisplayName("Card number with less than 16 digits fails")
    void shouldFailForLessThan16Digits() {
        assertThat(validator.validate("123456789012345")).isFalse();
    }

    @Test
    @DisplayName("Card number with more than 16 digits fails")
    void shouldFailForMoreThan16Digits() {
        assertThat(validator.validate("12345678901234567")).isFalse();
    }

    @Test
    @DisplayName("Card number with non-numeric characters fails")
    void shouldFailForNonNumericCharacters() {
        assertThat(validator.validate("123456789012345A")).isFalse();
    }

    @Test
    @DisplayName("Empty card number fails")
    void shouldFailForEmptyCardNumber() {
        assertThat(validator.validate("")).isFalse();
    }

    @Test
    @DisplayName("Null card number fails")
    void shouldFailForNullCardNumber() {
        assertThat(validator.validate(null)).isFalse();
    }
}
