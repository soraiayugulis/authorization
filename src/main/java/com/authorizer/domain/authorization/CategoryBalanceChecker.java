package com.authorizer.domain.authorization;

import com.authorizer.domain.Balance;
import com.authorizer.domain.Card;
import com.authorizer.domain.Category;
import com.authorizer.domain.CategoryStatus;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

public class CategoryBalanceChecker {

    public Optional<Category> checkBalance(Card card, Category category, BigDecimal amount) {
        if (card.getCategoryStatus(category) == CategoryStatus.INACTIVE) {
            return Optional.empty();
        }

        Map<Category, Balance> balances = getBalances(card);
        Balance categoryBalance = balances.get(category);
        if (categoryBalance != null && categoryBalance.getAmount().compareTo(amount) >= 0) {
            return Optional.of(category);
        }

        for (Category fallback : category.getFallbackChain()) {
            if (card.getCategoryStatus(fallback) == CategoryStatus.INACTIVE) {
                continue;
            }
            Balance fallbackBalance = balances.get(fallback);
            if (fallbackBalance != null && fallbackBalance.getAmount().compareTo(amount) >= 0) {
                return Optional.of(fallback);
            }
        }

        return Optional.empty();
    }

    private Map<Category, Balance> getBalances(Card card) {
        Map<Category, Balance> balances = new java.util.EnumMap<>(Category.class);
        for (Category cat : Category.values()) {
            card.getBalance(cat).ifPresent(b -> balances.put(cat, b));
        }
        return balances;
    }
}
