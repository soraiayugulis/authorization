package com.authorizer.domain.authorization;

import com.authorizer.domain.Balance;
import com.authorizer.domain.Category;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

public class CategoryBalanceChecker {

    public Optional<Category> checkBalance(Map<Category, Balance> balances, Category category, BigDecimal amount) {
        Balance categoryBalance = balances.get(category);
        if (categoryBalance != null && categoryBalance.getAmount().compareTo(amount) >= 0) {
            return Optional.of(category);
        }

        for (Category fallback : category.getFallbackChain()) {
            Balance fallbackBalance = balances.get(fallback);
            if (fallbackBalance != null && fallbackBalance.getAmount().compareTo(amount) >= 0) {
                return Optional.of(fallback);
            }
        }

        return Optional.empty();
    }
}
