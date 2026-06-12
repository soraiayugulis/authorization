package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.CardRepository;
import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.*;
import com.authorizer.domain.authorization.AuthorizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.UUID;

@RestController
@Tag(name = "Transactions", description = "Transaction authorization endpoint")
public class TransactionController {

    private final AuthorizationService authorizationService;
    private final CardRepository cardRepository;
    private final MerchantRepository merchantRepository;
    private final TransactionRepository transactionRepository;

    public TransactionController(AuthorizationService authorizationService,
                                  CardRepository cardRepository,
                                  MerchantRepository merchantRepository,
                                  TransactionRepository transactionRepository) {
        this.authorizationService = authorizationService;
        this.cardRepository = cardRepository;
        this.merchantRepository = merchantRepository;
        this.transactionRepository = transactionRepository;
    }

    @Operation(summary = "Authorize a transaction")
    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> authorize(@Valid @RequestBody TransactionRequest request) {
        Card card = cardRepository.findById(request.cardId())
                .orElseThrow(() -> new CardNotFoundException(request.cardId()));

        Merchant merchant = merchantRepository.findById(request.merchantId())
                .orElseThrow(() -> new MerchantNotFoundException(request.merchantId()));

        AuthorizationResult result = authorizationService.authorize(
                card, merchant, request.amount(), Collections.emptyList());

        Transaction transaction = new Transaction(
                UUID.randomUUID().toString(),
                card.getId(),
                merchant.getId(),
                request.amount(),
                merchant.getCategory(),
                result.getSourceCategory(),
                result.isApproved() ? TransactionStatus.APPROVED : TransactionStatus.DENIED,
                result.getAuthorizationCode(),
                result.getRejectionReason()
        );

        transactionRepository.save(transaction);
        cardRepository.update(card);

        return ResponseEntity.ok(TransactionResponse.from(transaction));
    }
}
