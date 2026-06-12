package com.authorizer.e2e;

import com.authorizer.domain.*;
import com.authorizer.domain.authorization.*;
import com.authorizer.domain.validation.TransactionAmountValidator;
import com.authorizer.infrastructure.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationFlowE2ETest {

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
    @DisplayName("Complete authorization flow succeeds")
    void shouldCompleteAuthorizationFlow() {
        Card card = registerCard("1234567890123456", "John Doe");
        addBalance(card, Category.FOOD, new BigDecimal("200.00"));
        Merchant merchant = registerMerchant("Supermarket", Category.FOOD);

        AuthorizationResult result = authorize(card, merchant, new BigDecimal("50.00"));

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getAuthorizationCode()).isNotNull();
        assertThat(card.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(new BigDecimal("150.00"));

        List<Transaction> history = transactionRepository.findByCardId(card.getId());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).getStatus()).isEqualTo(TransactionStatus.APPROVED);
    }

    @Test
    @DisplayName("MEAL fallback flow works end-to-end")
    void shouldUseMealFallbackEndToEnd() {
        Card card = registerCard("1234567890123456", "Jane Doe");
        addBalance(card, Category.MEAL, new BigDecimal("10.00"));
        addBalance(card, Category.FOOD, new BigDecimal("100.00"));
        Merchant merchant = registerMerchant("Restaurant", Category.MEAL);

        AuthorizationResult result = authorize(card, merchant, new BigDecimal("50.00"));

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getSourceCategory()).isEqualTo(Category.FOOD);
        assertThat(card.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(new BigDecimal("50.00"));
        assertThat(card.getBalance(Category.MEAL).get().getAmount())
                .isEqualByComparingTo(new BigDecimal("10.00"));
    }

    @Test
    @DisplayName("Denial flow works end-to-end")
    void shouldDenyEndToEnd() {
        Card card = registerCard("1234567890123456", "Bob");
        Merchant merchant = registerMerchant("Pharmacy", Category.PHARMACY);

        AuthorizationResult result = authorize(card, merchant, new BigDecimal("50.00"));

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("INSUFFICIENT_BALANCE");

        List<Transaction> history = transactionRepository.findByCardId(card.getId());
        assertThat(history).hasSize(1);
        assertThat(history.get(0).getStatus()).isEqualTo(TransactionStatus.DENIED);
    }

    @Test
    @DisplayName("Daily limit enforced end-to-end")
    void shouldEnforceDailyLimitEndToEnd() {
        Card card = registerCard("1234567890123456", "Alice");
        addBalance(card, Category.FOOD, new BigDecimal("3000.00"));
        Merchant merchant = registerMerchant("Market", Category.FOOD);

        authorize(card, merchant, new BigDecimal("1500.00"));
        List<Transaction> today = transactionRepository.findByCardId(card.getId());

        AuthorizationResult result = authService.authorize(card, merchant, new BigDecimal("600.00"), today);

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("DAILY_LIMIT_EXCEEDED");
    }

    private Card registerCard(String number, String holderName) {
        Card card = new Card(UUID.randomUUID().toString(), number, holderName);
        cardRepository.save(card);
        return card;
    }

    private void addBalance(Card card, Category category, BigDecimal amount) {
        card.addBalance(category, amount);
        cardRepository.update(card);
    }

    private Merchant registerMerchant(String name, Category category) {
        Merchant merchant = new Merchant(UUID.randomUUID().toString(), name, category);
        merchantRepository.save(merchant);
        return merchant;
    }

    private AuthorizationResult authorize(Card card, Merchant merchant, BigDecimal amount) {
        List<Transaction> today = transactionRepository.findByCardId(card.getId());
        AuthorizationResult result = authService.authorize(card, merchant, amount, today);

        Transaction tx = new Transaction(
                UUID.randomUUID().toString(),
                card.getId(), merchant.getId(), amount,
                merchant.getCategory(), result.getSourceCategory(),
                result.isApproved() ? TransactionStatus.APPROVED : TransactionStatus.DENIED,
                result.getAuthorizationCode(), result.getRejectionReason()
        );
        transactionRepository.save(tx);
        cardRepository.update(card);

        return result;
    }
}
