package com.authorizer.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryTest {

    @Test
    @DisplayName("Category enum contains all required values")
    void shouldContainAllRequiredValues() {
        assertThat(Category.values()).containsExactly(
                Category.FOOD,
                Category.MEAL,
                Category.TRANSPORTATION,
                Category.CULTURE,
                Category.PHARMACY,
                Category.GENERAL
        );
    }

    @Test
    @DisplayName("MEAL category returns FOOD as first fallback")
    void shouldReturnFoodAsFirstFallbackForMeal() {
        List<Category> fallbacks = Category.MEAL.getFallbackChain();

        assertThat(fallbacks)
                .isNotEmpty()
                .first()
                .isEqualTo(Category.FOOD);
    }

    @Test
    @DisplayName("MEAL category returns GENERAL as second fallback")
    void shouldReturnGeneralAsSecondFallbackForMeal() {
        List<Category> fallbacks = Category.MEAL.getFallbackChain();

        assertThat(fallbacks)
                .hasSize(2)
                .last()
                .isEqualTo(Category.GENERAL);
    }

    @Test
    @DisplayName("Non-MEAL categories return empty fallback chain")
    void shouldReturnEmptyFallbackChainForNonMealCategories() {
        for (Category category : Category.values()) {
            if (category != Category.MEAL) {
                assertThat(category.getFallbackChain())
                        .as("Fallback chain for %s should be empty", category)
                        .isEmpty();
            }
        }
    }
}
