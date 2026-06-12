package com.authorizer.domain.authorization;

import com.authorizer.domain.Transaction;
import com.authorizer.domain.TransactionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DailyTransactionLimitCheckerTest {

    private DailyTransactionLimitChecker checker;

    @BeforeEach
    void setUp() {
        checker = new DailyTransactionLimitChecker();
    }

    @Test
    @DisplayName("Transactions within daily limit are allowed")
    void shouldAllowTransactionsWithinDailyLimit() {
        List<Transaction> todayTransactions = List.of(
                approvedTransaction(new BigDecimal("500.00"))
        );

        assertThat(checker.isWithinLimit(todayTransactions, new BigDecimal("500.00"))).isTrue();
    }

    @Test
    @DisplayName("Transaction exceeding daily limit is denied")
    void shouldDenyTransactionExceedingDailyLimit() {
        List<Transaction> todayTransactions = List.of(
                approvedTransaction(new BigDecimal("1500.00"))
        );

        assertThat(checker.isWithinLimit(todayTransactions, new BigDecimal("600.00"))).isFalse();
    }

    @Test
    @DisplayName("Transaction exactly at daily limit (2000) is allowed")
    void shouldAllowTransactionExactlyAtDailyLimit() {
        List<Transaction> todayTransactions = List.of(
                approvedTransaction(new BigDecimal("1500.00"))
        );

        assertThat(checker.isWithinLimit(todayTransactions, new BigDecimal("500.00"))).isTrue();
    }

    @Test
    @DisplayName("Multiple transactions accumulate correctly")
    void shouldAccumulateMultipleTransactionsCorrectly() {
        List<Transaction> todayTransactions = List.of(
                approvedTransaction(new BigDecimal("200.00")),
                approvedTransaction(new BigDecimal("300.00")),
                approvedTransaction(new BigDecimal("400.00"))
        );

        assertThat(checker.isWithinLimit(todayTransactions, new BigDecimal("1100.00"))).isTrue();
        assertThat(checker.isWithinLimit(todayTransactions, new BigDecimal("1200.00"))).isFalse();
    }

    @Test
    @DisplayName("Denied transactions do not count toward daily limit")
    void shouldNotCountDeniedTransactions() {
        List<Transaction> transactions = List.of(
                new Transaction("1", "card-1", "merchant-1",
                        new BigDecimal("1500.00"), null, null,
                        TransactionStatus.DENIED, null, "REASON")
        );

        assertThat(checker.isWithinLimit(transactions, new BigDecimal("1000.00"))).isTrue();
    }

    @Test
    @DisplayName("Empty transaction list allows up to daily limit")
    void shouldAllowUpToDailyLimitWithNoTransactions() {
        assertThat(checker.isWithinLimit(Collections.emptyList(), new BigDecimal("2000.00"))).isTrue();
    }

    private Transaction approvedTransaction(BigDecimal amount) {
        return new Transaction(
                "tx", "card-1", "merchant-1",
                amount, null, null,
                TransactionStatus.APPROVED, "CODE", null
        );
    }
}
