package com.authorizer.domain.authorization;

import com.authorizer.domain.Transaction;
import com.authorizer.domain.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DailyTransactionLimitChecker {

    private static final BigDecimal DAILY_LIMIT = new BigDecimal("2000.00");

    public boolean isWithinLimit(List<Transaction> todayTransactions, BigDecimal amount) {
        BigDecimal todayTotal = todayTransactions.stream()
                .filter(tx -> tx.getStatus() == TransactionStatus.APPROVED)
                .filter(tx -> tx.getCreatedAt().toLocalDate().equals(LocalDate.now()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return todayTotal.add(amount).compareTo(DAILY_LIMIT) <= 0;
    }
}
