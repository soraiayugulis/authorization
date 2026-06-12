package com.authorizer.domain.authorization;

import com.authorizer.domain.Card;
import com.authorizer.domain.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryBalanceCheckerTest {

    private CategoryBalanceChecker checker;
    private Card card;

    @BeforeEach
    void setUp() {
        checker = new CategoryBalanceChecker();
        card = new Card("card-1", "1234567890123456", "John Doe");
    }

    @Test
    @DisplayName("Sufficient balance in requested category authorizes from that category")
    void shouldAuthorizeFromRequestedCategoryWhenSufficientBalance() {
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));

        Optional<Category> result = checker.checkBalance(card, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.FOOD);
    }

    @Test
    @DisplayName("Insufficient MEAL balance checks FOOD and authorizes from FOOD")
    void shouldFallbackToFoodWhenMealInsufficient() {
        card.addBalance(Category.MEAL, new BigDecimal("10.00"));
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));

        Optional<Category> result = checker.checkBalance(card, Category.MEAL, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.FOOD);
    }

    @Test
    @DisplayName("Insufficient MEAL and FOOD balance checks GENERAL and authorizes from GENERAL")
    void shouldFallbackToGeneralWhenMealAndFoodInsufficient() {
        card.addBalance(Category.MEAL, new BigDecimal("10.00"));
        card.addBalance(Category.FOOD, new BigDecimal("20.00"));
        card.addBalance(Category.GENERAL, new BigDecimal("100.00"));

        Optional<Category> result = checker.checkBalance(card, Category.MEAL, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.GENERAL);
    }

    @Test
    @DisplayName("Insufficient MEAL, FOOD, and GENERAL balance denies transaction")
    void shouldDenyWhenAllFallbacksInsufficient() {
        card.addBalance(Category.MEAL, new BigDecimal("10.00"));
        card.addBalance(Category.FOOD, new BigDecimal("20.00"));
        card.addBalance(Category.GENERAL, new BigDecimal("30.00"));

        Optional<Category> result = checker.checkBalance(card, Category.MEAL, new BigDecimal("50.00"));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Non-MEAL category with insufficient balance denies transaction")
    void shouldDenyNonMealCategoryWithInsufficientBalance() {
        card.addBalance(Category.FOOD, new BigDecimal("10.00"));

        Optional<Category> result = checker.checkBalance(card, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Exact balance match authorizes transaction")
    void shouldAuthorizeWhenExactBalanceMatch() {
        card.addBalance(Category.FOOD, new BigDecimal("50.00"));

        Optional<Category> result = checker.checkBalance(card, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.FOOD);
    }

    @Test
    @DisplayName("Zero balance denies transaction")
    void shouldDenyWhenZeroBalance() {
        Optional<Category> result = checker.checkBalance(card, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).isEmpty();
    }
}
