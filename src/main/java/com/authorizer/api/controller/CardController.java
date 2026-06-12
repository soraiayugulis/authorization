package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.CardRepository;
import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class CardController {

    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;

    public CardController(CardRepository cardRepository, TransactionRepository transactionRepository) {
        this.cardRepository = cardRepository;
        this.transactionRepository = transactionRepository;
    }

    @PostMapping("/cards")
    public ResponseEntity<CardResponse> registerCard(@Valid @RequestBody CardRegistrationRequest request) {
        Card card = new Card(UUID.randomUUID().toString(), request.number(), request.holderName());
        cardRepository.save(card);
        return ResponseEntity.ok(CardResponse.from(card));
    }

    @PostMapping("/cards/{cardId}/balance")
    public ResponseEntity<BalanceResponse> addBalance(@PathVariable String cardId,
                                                       @Valid @RequestBody BalanceAdditionRequest request) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        card.addBalance(request.category(), request.amount());
        cardRepository.update(card);

        Balance balance = card.getBalance(request.category()).orElseThrow();
        return ResponseEntity.ok(new BalanceResponse(
                request.category().name(), balance.getAmount(), balance.getLastUpdated()));
    }

    @GetMapping("/cards/{cardId}/balance/{category}")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String cardId,
                                                       @PathVariable String category) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        Category cat = Category.valueOf(category.toUpperCase());
        Balance balance = card.getBalance(cat)
                .orElseThrow(() -> new IllegalArgumentException("Invalid category"));

        return ResponseEntity.ok(new BalanceResponse(
                cat.name(), balance.getAmount(), balance.getLastUpdated()));
    }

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

    @PutMapping("/cards/{cardId}/status")
    public ResponseEntity<CardResponse> updateStatus(@PathVariable String cardId,
                                                      @Valid @RequestBody CardStatusUpdateRequest request) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        if (request.status() == CardStatus.INACTIVE) {
            card.deactivate();
        }
        cardRepository.update(card);

        return ResponseEntity.ok(CardResponse.from(card));
    }

    @GetMapping("/cards/{cardId}")
    public ResponseEntity<CardResponse> getCard(@PathVariable String cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new CardNotFoundException(cardId));

        return ResponseEntity.ok(CardResponse.from(card));
    }
}
