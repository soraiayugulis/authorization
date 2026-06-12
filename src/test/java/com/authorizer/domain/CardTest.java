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

    @Test
    @DisplayName("Card defaults all category statuses to ACTIVE when created")
    void shouldDefaultAllCategoryStatusesToActiveWhenCreated() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        for (Category category : Category.values()) {
            assertThat(card.getCategoryStatus(category))
                    .as("Category %s should be ACTIVE by default", category)
                    .isEqualTo(CategoryStatus.ACTIVE);
        }
    }

    @Test
    @DisplayName("Card changes category status to INACTIVE when deactivateCategory called")
    void shouldChangeCategoryStatusToInactiveWhenDeactivateCategoryCalled() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        card.deactivateCategory(Category.FOOD);

        assertThat(card.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.INACTIVE);
    }

    @Test
    @DisplayName("Card changes category status to ACTIVE when activateCategory called")
    void shouldChangeCategoryStatusToActiveWhenActivateCategoryCalled() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        card.deactivateCategory(Category.FOOD);

        card.activateCategory(Category.FOOD);

        assertThat(card.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.ACTIVE);
    }

    @Test
    @DisplayName("Deactivating a category does not change card-level status")
    void shouldNotChangeCardStatusWhenCategoryDeactivated() {
        Card card = new Card("1", "1234567890123456", "John Doe");

        card.deactivateCategory(Category.FOOD);

        assertThat(card.getStatus()).isEqualTo(CardStatus.ACTIVE);
    }

    @Test
    @DisplayName("Card sets all category statuses to INACTIVE when deactivated")
    void shouldSetAllCategoryStatusesToInactiveWhenCardDeactivated() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        card.deactivateCategory(Category.FOOD);

        card.deactivate();

        for (Category category : Category.values()) {
            assertThat(card.getCategoryStatus(category))
                    .as("Category %s should be INACTIVE after card deactivation", category)
                    .isEqualTo(CategoryStatus.INACTIVE);
        }
    }

    @Test
    @DisplayName("Card does not restore category statuses when reactivated")
    void shouldNotRestoreCategoryStatusesWhenCardReactivated() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        card.deactivate();

        card.activate();

        for (Category category : Category.values()) {
            assertThat(card.getCategoryStatus(category))
                    .as("Category %s should remain INACTIVE after card reactivation", category)
                    .isEqualTo(CategoryStatus.INACTIVE);
        }
    }
}
