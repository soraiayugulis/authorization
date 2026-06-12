package com.authorizer.infrastructure.fraud;

import com.authorizer.domain.*;
import com.authorizer.domain.fraud.FraudDetectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BasicFraudDetectionServiceTest {

    private FraudDetectionService fraudService;
    private Card card;

    @BeforeEach
    void setUp() {
        fraudService = new BasicFraudDetectionService();
        card = new Card("card-1", "1234567890123456", "John Doe");
    }

    @Test
    @DisplayName("No fraud detected for normal transaction")
    void shouldNotDetectFraudForNormalTransaction() {
        boolean fraudulent = fraudService.isFraudulent(card, new BigDecimal("50.00"), Collections.emptyList());

        assertThat(fraudulent).isFalse();
    }

    @Test
    @DisplayName("Fraud detected for rapid repeated transactions at same merchant")
    void shouldDetectFraudForRapidRepeatedTransactions() {
        List<Transaction> recent = List.of(
                createTransaction("merchant-1", new BigDecimal("50.00")),
                createTransaction("merchant-1", new BigDecimal("50.00")),
                createTransaction("merchant-1", new BigDecimal("50.00")),
                createTransaction("merchant-1", new BigDecimal("50.00"))
        );

        boolean fraudulent = fraudService.isFraudulent(card, new BigDecimal("50.00"), recent);

        assertThat(fraudulent).isTrue();
    }

    @Test
    @DisplayName("No fraud for transactions at different merchants")
    void shouldNotDetectFraudForDifferentMerchants() {
        List<Transaction> recent = List.of(
                createTransaction("merchant-1", new BigDecimal("50.00")),
                createTransaction("merchant-2", new BigDecimal("50.00")),
                createTransaction("merchant-3", new BigDecimal("50.00"))
        );

        boolean fraudulent = fraudService.isFraudulent(card, new BigDecimal("50.00"), recent);

        assertThat(fraudulent).isFalse();
    }

    @Test
    @DisplayName("Fraud detection is decoupled from authorization")
    void shouldBeDecoupledFromAuthorization() {
        boolean fraudulent = fraudService.isFraudulent(card, new BigDecimal("100.00"), Collections.emptyList());

        assertThat(fraudulent).isFalse();
    }

    private Transaction createTransaction(String merchantId, BigDecimal amount) {
        return new Transaction(
                java.util.UUID.randomUUID().toString(),
                "card-1", merchantId, amount,
                Category.FOOD, Category.FOOD,
                TransactionStatus.APPROVED, "CODE-1234-5678", null
        );
    }
}
