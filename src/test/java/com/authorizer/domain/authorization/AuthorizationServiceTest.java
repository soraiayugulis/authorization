package com.authorizer.domain.authorization;

import com.authorizer.domain.*;
import com.authorizer.domain.fraud.FraudDetectionService;
import com.authorizer.domain.validation.TransactionAmountValidator;
import com.authorizer.infrastructure.fraud.BasicFraudDetectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationServiceTest {

    private AuthorizationService service;
    private Card activeCard;
    private Merchant foodMerchant;

    @BeforeEach
    void setUp() {
        service = new AuthorizationService(
                new TransactionAmountValidator(),
                new CategoryBalanceChecker(),
                new DailyTransactionLimitChecker(),
                new AuthorizationCodeGenerator(),
                null
        );

        activeCard = new Card("card-1", "1234567890123456", "John Doe");
        foodMerchant = new Merchant("merchant-1", "Supermarket", Category.FOOD);
    }

    @Test
    @DisplayName("Successful authorization with sufficient balance")
    void shouldAuthorizeWhenSufficientBalance() {
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getAuthorizationCode()).isNotNull();
        assertThat(result.getSourceCategory()).isEqualTo(Category.FOOD);
        assertThat(activeCard.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(new BigDecimal("50.00"));
    }

    @Test
    @DisplayName("Authorization denied for inactive card")
    void shouldDenyForInactiveCard() {
        activeCard.deactivate();

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("CARD_INACTIVE");
    }

    @Test
    @DisplayName("Authorization denied for invalid amount")
    void shouldDenyForInvalidAmount() {
        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, BigDecimal.ZERO, List.of()
        );

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("INVALID_AMOUNT");
    }

    @Test
    @DisplayName("Authorization denied for insufficient balance")
    void shouldDenyForInsufficientBalance() {
        activeCard.addBalance(Category.FOOD, new BigDecimal("10.00"));

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("INSUFFICIENT_BALANCE");
    }

    @Test
    @DisplayName("Authorization uses MEAL fallback correctly")
    void shouldUseMealFallbackCorrectly() {
        Merchant mealMerchant = new Merchant("merchant-2", "Restaurant", Category.MEAL);
        activeCard.addBalance(Category.MEAL, new BigDecimal("10.00"));
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));

        AuthorizationResult result = service.authorize(
                activeCard, mealMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getSourceCategory()).isEqualTo(Category.FOOD);
    }

    @Test
    @DisplayName("Authorization denied for daily limit exceeded")
    void shouldDenyForDailyLimitExceeded() {
        activeCard.addBalance(Category.FOOD, new BigDecimal("3000.00"));
        List<Transaction> todayTransactions = List.of(
                new Transaction("tx-1", "card-1", "merchant-1",
                        new BigDecimal("1500.00"), Category.FOOD, Category.FOOD,
                        TransactionStatus.APPROVED, "CODE-1234-5678", null)
        );

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("600.00"), todayTransactions
        );

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("DAILY_LIMIT_EXCEEDED");
    }

    @Test
    @DisplayName("Authorization code is generated for approved transactions")
    void shouldGenerateAuthorizationCodeForApprovedTransactions() {
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getAuthorizationCode()).matches("[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}");
    }

    @Test
    @DisplayName("Transaction denied when fraud detected")
    void shouldDenyWhenFraudDetected() {
        AuthorizationService fraudService = new AuthorizationService(
                new TransactionAmountValidator(),
                new CategoryBalanceChecker(),
                new DailyTransactionLimitChecker(),
                new AuthorizationCodeGenerator(),
                new BasicFraudDetectionService()
        );
        activeCard.addBalance(Category.FOOD, new BigDecimal("500.00"));

        List<Transaction> recent = List.of(
                new Transaction("tx-1", "card-1", "merchant-1",
                        new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                        TransactionStatus.APPROVED, "C1", null),
                new Transaction("tx-2", "card-1", "merchant-1",
                        new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                        TransactionStatus.APPROVED, "C2", null),
                new Transaction("tx-3", "card-1", "merchant-1",
                        new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                        TransactionStatus.APPROVED, "C3", null)
        );

        AuthorizationResult result = fraudService.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), recent
        );

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("FRAUD_DETECTED");
    }

    @Test
    @DisplayName("Transaction proceeds when no fraud detected")
    void shouldProceedWhenNoFraudDetected() {
        AuthorizationService fraudService = new AuthorizationService(
                new TransactionAmountValidator(),
                new CategoryBalanceChecker(),
                new DailyTransactionLimitChecker(),
                new AuthorizationCodeGenerator(),
                new BasicFraudDetectionService()
        );
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));

        AuthorizationResult result = fraudService.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isTrue();
    }

    @Test
    @DisplayName("Transaction denied with CATEGORY_INACTIVE when category is inactive")
    void shouldDenyWithCategoryInactiveWhenCategoryIsInactive() {
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));
        activeCard.deactivateCategory(Category.FOOD);

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("CATEGORY_INACTIVE");
        assertThat(activeCard.getBalance(Category.FOOD).get().getAmount())
                .isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    @DisplayName("Transaction proceeds to balance check when category is active")
    void shouldProceedToBalanceCheckWhenCategoryIsActive() {
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));

        AuthorizationResult result = service.authorize(
                activeCard, foodMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getRejectionReason()).isNull();
    }

    @Test
    @DisplayName("MEAL fallback skips inactive FOOD and uses GENERAL")
    void shouldSkipInactiveFoodInMealFallbackAndUseGeneral() {
        Merchant mealMerchant = new Merchant("merchant-2", "Restaurant", Category.MEAL);
        activeCard.addBalance(Category.MEAL, new BigDecimal("10.00"));
        activeCard.addBalance(Category.FOOD, new BigDecimal("100.00"));
        activeCard.addBalance(Category.GENERAL, new BigDecimal("50.00"));
        activeCard.deactivateCategory(Category.FOOD);

        AuthorizationResult result = service.authorize(
                activeCard, mealMerchant, new BigDecimal("50.00"), List.of()
        );

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getSourceCategory()).isEqualTo(Category.GENERAL);
    }
}
