package com.authorizer.infrastructure.fraud;

import com.authorizer.domain.Card;
import com.authorizer.domain.Transaction;
import com.authorizer.domain.fraud.FraudDetectionService;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class BasicFraudDetectionService implements FraudDetectionService {

    private static final int RAPID_TRANSACTION_THRESHOLD = 3;

    @Override
    public boolean isFraudulent(Card card, BigDecimal amount, List<Transaction> recentTransactions) {
        if (recentTransactions == null || recentTransactions.isEmpty()) {
            return false;
        }

        Map<String, Long> merchantCounts = recentTransactions.stream()
                .collect(Collectors.groupingBy(Transaction::getMerchantId, Collectors.counting()));

        return merchantCounts.values().stream()
                .anyMatch(count -> count >= RAPID_TRANSACTION_THRESHOLD);
    }
}
