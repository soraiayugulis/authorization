package com.authorizer.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public final class Balance {

    private final BigDecimal amount;
    private final LocalDateTime lastUpdated;

    public Balance(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount must not be negative");
        }
        this.amount = amount;
        this.lastUpdated = LocalDateTime.now();
    }

    private Balance(BigDecimal amount, LocalDateTime lastUpdated) {
        this.amount = amount;
        this.lastUpdated = lastUpdated;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public Balance add(BigDecimal value) {
        return new Balance(this.amount.add(value));
    }

    public Balance subtract(BigDecimal value) {
        if (value.compareTo(this.amount) > 0) {
            throw new IllegalArgumentException("Insufficient balance");
        }
        return new Balance(this.amount.subtract(value));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Balance balance)) return false;
        return amount.compareTo(balance.amount) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount);
    }
}
