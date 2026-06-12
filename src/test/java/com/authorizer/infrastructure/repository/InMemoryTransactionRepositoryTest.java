package com.authorizer.infrastructure.repository;

import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.Category;
import com.authorizer.domain.Transaction;
import com.authorizer.domain.TransactionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTransactionRepositoryTest {

    private TransactionRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryTransactionRepository();
    }

    @Test
    @DisplayName("Transaction is saved and retrieved")
    void shouldSaveAndRetrieveTransaction() {
        Transaction tx = createTransaction("1", "card-1", new BigDecimal("50.00"));
        repository.save(tx);

        Optional<Transaction> found = repository.findById("1");

        assertThat(found).isPresent();
        assertThat(found.get().getAmount()).isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    @DisplayName("Transactions are found by cardId in chronological order")
    void shouldFindTransactionsByCardIdInChronologicalOrder() {
        Transaction tx1 = createTransaction("1", "card-1", new BigDecimal("10.00"));
        Transaction tx2 = createTransaction("2", "card-1", new BigDecimal("20.00"));
        Transaction tx3 = createTransaction("3", "card-2", new BigDecimal("30.00"));

        repository.save(tx1);
        repository.save(tx2);
        repository.save(tx3);

        List<Transaction> card1Transactions = repository.findByCardId("card-1");

        assertThat(card1Transactions).hasSize(2);
        assertThat(card1Transactions.get(0).getId()).isEqualTo("1");
        assertThat(card1Transactions.get(1).getId()).isEqualTo("2");
    }

    @Test
    @DisplayName("Empty list returned for card with no transactions")
    void shouldReturnEmptyListForCardWithNoTransactions() {
        List<Transaction> transactions = repository.findByCardId("nonexistent");

        assertThat(transactions).isEmpty();
    }

    private Transaction createTransaction(String id, String cardId, BigDecimal amount) {
        return new Transaction(id, cardId, "merchant-1", amount,
                Category.FOOD, Category.FOOD,
                TransactionStatus.APPROVED, "CODE-1234-5678", null);
    }
}
