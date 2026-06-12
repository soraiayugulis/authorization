package com.authorizer.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardTest {

    @Test
    @DisplayName("Card is created with valid data")
    void shouldCreateCardWithValidData() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        assertThat(card.getId()).isEqualTo("1");
        assertThat(card.getNumber()).isEqualTo("1234567890123456");
        assertThat(card.getHolderName()).isEqualTo("John Doe");
        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
        assertThat(card.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Card rejects invalid card number format")
    void shouldRejectInvalidCardNumberFormat() {
        assertThatThrownBy(() -> new Card("1", "123", "John Doe"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Card number must be exactly 16 digits");
    }

    @Test
    @DisplayName("Card rejects card number with non-numeric characters")
    void shouldRejectCardNumberWithNonNumericCharacters() {
        assertThatThrownBy(() -> new Card("1", "123456789012345A", "John Doe"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Card number must contain only digits");
    }

    @Test
    @DisplayName("Card initializes with zero balance for all categories")
    void shouldInitializeWithZeroBalanceForAllCategories() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        for (Category category : Category.values()) {
            assertThat(card.getBalance(category))
                    .as("Balance for %s should be zero", category)
                    .isPresent();
            assertThat(card.getBalance(category).get().getAmount())
                    .isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    @Test
    @DisplayName("Card status can be changed")
    void shouldChangeCardStatus() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        card.deactivate();

        assertThat(card.getStatus()).isEqualTo(CardStatus.INACTIVE);
    }

    @Test
    @DisplayName("Card balance can be updated per category")
    void shouldUpdateBalancePerCategory() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        card.addBalance(Category.FOOD, new BigDecimal("100.00"));

        assertThat(card.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Card rejects null or empty holder name")
    void shouldRejectNullOrEmptyHolderName() {
        assertThatThrownBy(() -> new Card("1", "1234567890123456", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Holder name must not be blank");

        assertThatThrownBy(() -> new Card("1", "1234567890123456", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Holder name must not be blank");
    }
}
