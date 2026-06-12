package com.authorizer.domain.fraud;

import com.authorizer.domain.Card;
import com.authorizer.domain.Transaction;

import java.math.BigDecimal;
import java.util.List;

public interface FraudDetectionService {
    boolean isFraudulent(Card card, BigDecimal amount, List<Transaction> recentTransactions);
}
