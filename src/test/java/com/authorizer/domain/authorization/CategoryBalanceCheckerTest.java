package com.authorizer.domain.authorization;

import com.authorizer.domain.Balance;
import com.authorizer.domain.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryBalanceCheckerTest {

    private CategoryBalanceChecker checker;
    private Map<Category, Balance> balances;

    @BeforeEach
    void setUp() {
        checker = new CategoryBalanceChecker();
        balances = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            balances.put(category, new Balance(BigDecimal.ZERO));
        }
    }

    @Test
    @DisplayName("Sufficient balance in requested category authorizes from that category")
    void shouldAuthorizeFromRequestedCategoryWhenSufficientBalance() {
        balances.put(Category.FOOD, new Balance(new BigDecimal("100.00")));

        Optional<Category> result = checker.checkBalance(balances, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.FOOD);
    }

    @Test
    @DisplayName("Insufficient MEAL balance checks FOOD and authorizes from FOOD")
    void shouldFallbackToFoodWhenMealInsufficient() {
        balances.put(Category.MEAL, new Balance(new BigDecimal("10.00")));
        balances.put(Category.FOOD, new Balance(new BigDecimal("100.00")));

        Optional<Category> result = checker.checkBalance(balances, Category.MEAL, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.FOOD);
    }

    @Test
    @DisplayName("Insufficient MEAL and FOOD balance checks GENERAL and authorizes from GENERAL")
    void shouldFallbackToGeneralWhenMealAndFoodInsufficient() {
        balances.put(Category.MEAL, new Balance(new BigDecimal("10.00")));
        balances.put(Category.FOOD, new Balance(new BigDecimal("20.00")));
        balances.put(Category.GENERAL, new Balance(new BigDecimal("100.00")));

        Optional<Category> result = checker.checkBalance(balances, Category.MEAL, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.GENERAL);
    }

    @Test
    @DisplayName("Insufficient MEAL, FOOD, and GENERAL balance denies transaction")
    void shouldDenyWhenAllFallbacksInsufficient() {
        balances.put(Category.MEAL, new Balance(new BigDecimal("10.00")));
        balances.put(Category.FOOD, new Balance(new BigDecimal("20.00")));
        balances.put(Category.GENERAL, new Balance(new BigDecimal("30.00")));

        Optional<Category> result = checker.checkBalance(balances, Category.MEAL, new BigDecimal("50.00"));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Non-MEAL category with insufficient balance denies transaction")
    void shouldDenyNonMealCategoryWithInsufficientBalance() {
        balances.put(Category.FOOD, new Balance(new BigDecimal("10.00")));

        Optional<Category> result = checker.checkBalance(balances, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Exact balance match authorizes transaction")
    void shouldAuthorizeWhenExactBalanceMatch() {
        balances.put(Category.FOOD, new Balance(new BigDecimal("50.00")));

        Optional<Category> result = checker.checkBalance(balances, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).hasValue(Category.FOOD);
    }

    @Test
    @DisplayName("Zero balance denies transaction")
    void shouldDenyWhenZeroBalance() {
        Optional<Category> result = checker.checkBalance(balances, Category.FOOD, new BigDecimal("50.00"));

        assertThat(result).isEmpty();
    }
}
