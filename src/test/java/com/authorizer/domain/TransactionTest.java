package com.authorizer.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionTest {

    @Test
    @DisplayName("Transaction is created with valid data")
    void shouldCreateTransactionWithValidData() {
        Transaction transaction = new Transaction(
                "1", "card-1", "merchant-1",
                new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                TransactionStatus.APPROVED, "ABCD-1234-EFGH", null
        );

        assertThat(transaction.getId()).isEqualTo("1");
        assertThat(transaction.getCardId()).isEqualTo("card-1");
        assertThat(transaction.getMerchantId()).isEqualTo("merchant-1");
        assertThat(transaction.getAmount()).isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(transaction.getCategory()).isEqualTo(Category.FOOD);
        assertThat(transaction.getSourceCategory()).isEqualTo(Category.FOOD);
        assertThat(transaction.getStatus()).isEqualTo(TransactionStatus.APPROVED);
        assertThat(transaction.getAuthorizationCode()).isEqualTo("ABCD-1234-EFGH");
        assertThat(transaction.getRejectionReason()).isNull();
        assertThat(transaction.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Transaction tracks both requested and source category")
    void shouldTrackBothRequestedAndSourceCategory() {
        Transaction transaction = new Transaction(
                "1", "card-1", "merchant-1",
                new BigDecimal("50.00"), Category.MEAL, Category.FOOD,
                TransactionStatus.APPROVED, "ABCD-1234-EFGH", null
        );

        assertThat(transaction.getCategory()).isEqualTo(Category.MEAL);
        assertThat(transaction.getSourceCategory()).isEqualTo(Category.FOOD);
    }

    @Test
    @DisplayName("Transaction with APPROVED status has authorization code")
    void shouldHaveAuthorizationCodeWhenApproved() {
        Transaction transaction = new Transaction(
                "1", "card-1", "merchant-1",
                new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                TransactionStatus.APPROVED, "ABCD-1234-EFGH", null
        );

        assertThat(transaction.getAuthorizationCode()).isNotNull();
    }

    @Test
    @DisplayName("Transaction with DENIED status has rejection reason")
    void shouldHaveRejectionReasonWhenDenied() {
        Transaction transaction = new Transaction(
                "1", "card-1", "merchant-1",
                new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                TransactionStatus.DENIED, null, "INSUFFICIENT_BALANCE"
        );

        assertThat(transaction.getRejectionReason()).isEqualTo("INSUFFICIENT_BALANCE");
        assertThat(transaction.getAuthorizationCode()).isNull();
    }

    @Test
    @DisplayName("Transaction timestamp is set automatically")
    void shouldSetTimestampAutomatically() {
        Transaction transaction = new Transaction(
                "1", "card-1", "merchant-1",
                new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                TransactionStatus.APPROVED, "ABCD-1234-EFGH", null
        );

        assertThat(transaction.getCreatedAt()).isNotNull();
    }
}
