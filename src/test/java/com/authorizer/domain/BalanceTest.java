package com.authorizer.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BalanceTest {

    @Test
    @DisplayName("Balance is created with valid amount")
    void shouldCreateBalanceWithValidAmount() {
        Balance balance = new Balance(new BigDecimal("100.00"));

        assertThat(balance.getAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Balance rejects negative amounts")
    void shouldRejectNegativeAmount() {
        assertThatThrownBy(() -> new Balance(new BigDecimal("-1.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Amount must not be negative");
    }

    @Test
    @DisplayName("Balance tracks last updated timestamp")
    void shouldTrackLastUpdatedTimestamp() {
        LocalDateTime before = LocalDateTime.now();
        Balance balance = new Balance(new BigDecimal("50.00"));
        LocalDateTime after = LocalDateTime.now();

        assertThat(balance.getLastUpdated())
                .isAfterOrEqualTo(before)
                .isBeforeOrEqualTo(after);
    }

    @Test
    @DisplayName("Balance is immutable")
    void shouldBeImmutable() {
        Balance balance = new Balance(new BigDecimal("100.00"));
        Balance updated = balance.add(new BigDecimal("50.00"));

        assertThat(balance.getAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(updated.getAmount()).isEqualByComparingTo(new BigDecimal("150.00"));
        assertThat(updated).isNotSameAs(balance);
    }

    @Test
    @DisplayName("Balance subtract returns new instance with reduced amount")
    void shouldSubtractAndReturnNewInstance() {
        Balance balance = new Balance(new BigDecimal("100.00"));
        Balance result = balance.subtract(new BigDecimal("30.00"));

        assertThat(balance.getAmount()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(result.getAmount()).isEqualByComparingTo(new BigDecimal("70.00"));
    }

    @Test
    @DisplayName("Balance subtract rejects when amount exceeds balance")
    void shouldRejectSubtractWhenAmountExceedsBalance() {
        Balance balance = new Balance(new BigDecimal("50.00"));

        assertThatThrownBy(() -> balance.subtract(new BigDecimal("100.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Insufficient balance");
    }
}
