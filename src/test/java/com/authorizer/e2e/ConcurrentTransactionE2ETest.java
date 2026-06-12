package com.authorizer.e2e;

import com.authorizer.domain.*;
import com.authorizer.domain.authorization.*;
import com.authorizer.domain.validation.TransactionAmountValidator;
import com.authorizer.infrastructure.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ConcurrentTransactionE2ETest {

    private AuthorizationService authService;
    private InMemoryCardRepository cardRepository;
    private InMemoryMerchantRepository merchantRepository;
    private InMemoryTransactionRepository transactionRepository;

    @BeforeEach
    void setUp() {
        cardRepository = new InMemoryCardRepository();
        merchantRepository = new InMemoryMerchantRepository();
        transactionRepository = new InMemoryTransactionRepository();

        authService = new AuthorizationService(
                new TransactionAmountValidator(),
                new CategoryBalanceChecker(),
                new DailyTransactionLimitChecker(),
                new AuthorizationCodeGenerator(),
                null
        );
    }

    @Test
    @DisplayName("Concurrent transactions do not cause balance inconsistencies")
    void shouldNotCauseBalanceInconsistencies() throws Exception {
        Card card = new Card(UUID.randomUUID().toString(), "1234567890123456", "Concurrent User");
        card.addBalance(Category.FOOD, new BigDecimal("1000.00"));
        cardRepository.save(card);

        Merchant merchant = new Merchant(UUID.randomUUID().toString(), "Store", Category.FOOD);
        merchantRepository.save(merchant);

        int threadCount = 10;
        BigDecimal amountPerTx = new BigDecimal("10.00");
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger approvedCount = new AtomicInteger(0);
        List<Exception> errors = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    synchronized (card.getId().intern()) {
                        Card currentCard = cardRepository.findById(card.getId()).orElseThrow();
                        List<Transaction> today = transactionRepository.findByCardId(currentCard.getId());

                        AuthorizationResult result = authService.authorize(
                                currentCard, merchant, amountPerTx, today);

                        if (result.isApproved()) {
                            approvedCount.incrementAndGet();
                            Transaction tx = new Transaction(
                                    UUID.randomUUID().toString(),
                                    currentCard.getId(), merchant.getId(), amountPerTx,
                                    merchant.getCategory(), result.getSourceCategory(),
                                    TransactionStatus.APPROVED, result.getAuthorizationCode(), null
                            );
                            transactionRepository.save(tx);
                            cardRepository.update(currentCard);
                        }
                    }
                } catch (Exception e) {
                    synchronized (errors) {
                        errors.add(e);
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        Card finalCard = cardRepository.findById(card.getId()).orElseThrow();
        BigDecimal expectedBalance = new BigDecimal("1000.00")
                .subtract(amountPerTx.multiply(new BigDecimal(approvedCount.get())));

        assertThat(finalCard.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(expectedBalance);
        assertThat(errors).isEmpty();
    }

    @Test
    @DisplayName("Concurrent transactions are processed sequentially per card")
    void shouldProcessSequentiallyPerCard() throws Exception {
        Card card = new Card(UUID.randomUUID().toString(), "1234567890123456", "Sequential User");
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.save(card);

        Merchant merchant = new Merchant(UUID.randomUUID().toString(), "Store", Category.FOOD);
        merchantRepository.save(merchant);

        int threadCount = 5;
        BigDecimal amountPerTx = new BigDecimal("20.00");
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger approvedCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    synchronized (card.getId().intern()) {
                        Card currentCard = cardRepository.findById(card.getId()).orElseThrow();
                        List<Transaction> today = transactionRepository.findByCardId(currentCard.getId());

                        AuthorizationResult result = authService.authorize(
                                currentCard, merchant, amountPerTx, today);

                        if (result.isApproved()) {
                            approvedCount.incrementAndGet();
                            Transaction tx = new Transaction(
                                    UUID.randomUUID().toString(),
                                    currentCard.getId(), merchant.getId(), amountPerTx,
                                    merchant.getCategory(), result.getSourceCategory(),
                                    TransactionStatus.APPROVED, result.getAuthorizationCode(), null
                            );
                            transactionRepository.save(tx);
                            cardRepository.update(currentCard);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        Card finalCard = cardRepository.findById(card.getId()).orElseThrow();
        BigDecimal expectedBalance = new BigDecimal("100.00")
                .subtract(amountPerTx.multiply(new BigDecimal(approvedCount.get())));

        assertThat(finalCard.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(expectedBalance);
        assertThat(approvedCount.get()).isEqualTo(5);
    }
}
