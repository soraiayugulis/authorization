package com.authorizer.domain.authorization;

import com.authorizer.domain.*;
import com.authorizer.domain.validation.TransactionAmountValidator;
import com.authorizer.domain.validation.ValidationResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class AuthorizationService {

    private final TransactionAmountValidator amountValidator;
    private final CategoryBalanceChecker balanceChecker;
    private final DailyTransactionLimitChecker dailyLimitChecker;
    private final AuthorizationCodeGenerator codeGenerator;

    public AuthorizationService(TransactionAmountValidator amountValidator,
                                CategoryBalanceChecker balanceChecker,
                                DailyTransactionLimitChecker dailyLimitChecker,
                                AuthorizationCodeGenerator codeGenerator) {
        this.amountValidator = amountValidator;
        this.balanceChecker = balanceChecker;
        this.dailyLimitChecker = dailyLimitChecker;
        this.codeGenerator = codeGenerator;
    }

    public AuthorizationResult authorize(Card card, Merchant merchant, BigDecimal amount,
                                         List<Transaction> todayTransactions) {
        if (!card.isActive()) {
            return AuthorizationResult.denied("CARD_INACTIVE");
        }

        ValidationResult amountValidation = amountValidator.validate(amount);
        if (!amountValidation.isValid()) {
            return AuthorizationResult.denied(amountValidation.getError());
        }

        if (!dailyLimitChecker.isWithinLimit(todayTransactions, amount)) {
            return AuthorizationResult.denied("DAILY_LIMIT_EXCEEDED");
        }

        Category requestedCategory = merchant.getCategory();
        Optional<Category> sourceCategory = balanceChecker.checkBalance(
                getBalances(card), requestedCategory, amount
        );

        if (sourceCategory.isPresent()) {
            Category actualCategory = sourceCategory.get();
            card.subtractBalance(actualCategory, amount);
            String code = codeGenerator.generate();
            return AuthorizationResult.approved(code, actualCategory);
        }

        return AuthorizationResult.denied("INSUFFICIENT_BALANCE");
    }

    private java.util.Map<Category, Balance> getBalances(Card card) {
        java.util.Map<Category, Balance> balances = new java.util.EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            card.getBalance(category).ifPresent(b -> balances.put(category, b));
        }
        return balances;
    }
}
