package com.authorizer.infrastructure.repository;

import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.Transaction;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTransactionRepository implements TransactionRepository {

    private final Map<String, Transaction> store = new ConcurrentHashMap<>();

    @Override
    public Transaction save(Transaction transaction) {
        store.put(transaction.getId(), transaction);
        return transaction;
    }

    @Override
    public Optional<Transaction> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Transaction> findByCardId(String cardId) {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(90);

        return store.values().stream()
                .filter(tx -> tx.getCardId().equals(cardId))
                .filter(tx -> tx.getCreatedAt().isAfter(cutoff))
                .sorted(Comparator.comparing(Transaction::getCreatedAt))
                .toList();
    }
}
