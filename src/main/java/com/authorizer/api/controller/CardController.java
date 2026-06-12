package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.CardRepository;
import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.*;
import io.architecture.featureflag.core.FeatureFlagClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@RestController
@Tag(name = "Cards", description = "Card registration and management endpoints")
public class CardController {

    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final FeatureFlagClient featureFlagClient;

    public CardController(CardRepository cardRepository, TransactionRepository transactionRepository, FeatureFlagClient featureFlagClient) {
        this.cardRepository = cardRepository;
        this.transactionRepository = transactionRepository;
        this.featureFlagClient = featureFlagClient;
    }

    private <T> ResponseEntity<T> withFeatureFlag(String flagKey, Supplier<ResponseEntity<T>> onActive, Supplier<ResponseEntity<T>> onDisable) {
        if (featureFlagClient.isActive(flagKey, null)) {
            return onActive.get();
        } else {
            return onDisable.get();
        }
    }

    @Operation(summary = "Register a new card")
    @PostMapping("/cards")
    public ResponseEntity<CardResponse> registerCard(@Valid @RequestBody CardRegistrationRequest request) {
        Card card = new Card(UUID.randomUUID().toString(), request.number(), request.holderName());
        cardRepository.save(card);
        return ResponseEntity.ok(CardResponse.from(card));
    }

    @Operation(summary = "Add balance to a card category")
    @PostMapping("/cards/{cardId}/balance")
    public ResponseEntity<BalanceResponse> addBalance(@PathVariable String cardId,
                                                       @Valid @RequestBody BalanceAdditionRequest request) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        card.addBalance(request.category(), request.amount());
        cardRepository.update(card);

        Balance balance = card.getBalance(request.category()).orElseThrow();
        return ResponseEntity.ok(new BalanceResponse(
                request.category().name(), balance.getAmount(), balance.getLastUpdated(), card.getCategoryStatus(request.category())));
    }

    @Operation(summary = "Query balance for a category")
    @GetMapping("/cards/{cardId}/balance/{category}")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String cardId,
                                                       @PathVariable String category) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        Category cat = Category.valueOf(category.toUpperCase());
        Balance balance = card.getBalance(cat)
                .orElseThrow(() -> new IllegalArgumentException("Invalid category"));

        return ResponseEntity.ok(new BalanceResponse(
                cat.name(), balance.getAmount(), balance.getLastUpdated(), card.getCategoryStatus(cat)));
    }

    @Operation(summary = "Get transaction history for a card")
    @GetMapping("/cards/{cardId}/transactions")
    public ResponseEntity<TransactionHistoryResponse> getTransactionHistory(@PathVariable String cardId) {
        cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        List<Transaction> transactions = transactionRepository.findByCardId(cardId);
        List<TransactionResponse> responses = transactions.stream()
                .map(TransactionResponse::from)
                .toList();

        return ResponseEntity.ok(new TransactionHistoryResponse(responses));
    }

    @Operation(summary = "Update card status")
    @PutMapping("/cards/{cardId}/status")
    public ResponseEntity<?> updateStatus(@PathVariable String cardId,
                                                      @Valid @RequestBody CardStatusUpdateRequest request) {
        return withFeatureFlag("ft-categories-on-off",
                () -> {
                    Card card = cardRepository.findById(cardId)
                            .orElseThrow(() -> new CardNotFoundException(cardId));

                    if (request.status() == CardStatus.INACTIVE) {
                        card.deactivate();
                    } else if (request.status() == CardStatus.ACTIVE) {
                        card.activate();
                    }
                    cardRepository.update(card);

                    return ResponseEntity.ok(CardResponse.from(card));
                },
                () -> ResponseEntity.status(503).body(new FeatureDisabledResponse(
                        "FEATURE_DISABLED",
                        "Feature flag 'ft-categories-on-off' is disabled"
                )));
    }

    @Operation(summary = "Update category status")
    @PutMapping("/cards/{cardId}/categories/{category}/status")
    public ResponseEntity<?> updateCategoryStatus(@PathVariable String cardId,
                                                   @PathVariable String category,
                                                   @Valid @RequestBody CategoryStatusUpdateRequest request) {
        return withFeatureFlag("ft-categories-on-off",
                () -> {
                    Card card = cardRepository.findById(cardId)
                            .orElseThrow(() -> new CardNotFoundException(cardId));

                    Category cat;
                    try {
                        cat = Category.valueOf(category.toUpperCase());
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException("Invalid category: " + category);
                    }

                    if (card.getBalance(cat).isEmpty() || card.getBalance(cat).get().getAmount().compareTo(BigDecimal.ZERO) == 0) {
                        throw new IllegalArgumentException("Category not registered on card");
                    }

                    if (request.status() == CategoryStatus.INACTIVE) {
                        card.deactivateCategory(cat);
                    } else if (request.status() == CategoryStatus.ACTIVE) {
                        card.activateCategory(cat);
                    }
                    cardRepository.update(card);

                    return ResponseEntity.ok(new CategoryStatusResponse(cat.name(), card.getCategoryStatus(cat)));
                },
                () -> ResponseEntity.status(503).body(new FeatureDisabledResponse(
                        "FEATURE_DISABLED",
                        "Feature flag 'ft-categories-on-off' is disabled"
                )));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> handleIllegalArgumentException(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(new FeatureDisabledResponse("INVALID_REQUEST", ex.getMessage()));
    }

    @Operation(summary = "Get card details")
    @GetMapping("/cards/{cardId}")
    public ResponseEntity<CardResponse> getCard(@PathVariable String cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        return ResponseEntity.ok(CardResponse.from(card));
    }
}
