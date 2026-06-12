package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.CardRepository;
import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.*;
import com.authorizer.domain.authorization.*;
import com.authorizer.domain.validation.TransactionAmountValidator;
import com.authorizer.infrastructure.repository.InMemoryCardRepository;
import com.authorizer.infrastructure.repository.InMemoryMerchantRepository;
import com.authorizer.infrastructure.repository.InMemoryTransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.Collections;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TransactionControllerTest {

    private MockMvc mockMvc;
    private CardRepository cardRepository;
    private MerchantRepository merchantRepository;
    private TransactionRepository transactionRepository;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        cardRepository = new InMemoryCardRepository();
        merchantRepository = new InMemoryMerchantRepository();
        transactionRepository = new InMemoryTransactionRepository();
        objectMapper = new ObjectMapper();

        AuthorizationService authService = new AuthorizationService(
                new TransactionAmountValidator(),
                new CategoryBalanceChecker(),
                new DailyTransactionLimitChecker(),
                new AuthorizationCodeGenerator(),
                null
        );

        mockMvc = MockMvcBuilders
                .standaloneSetup(new TransactionController(
                        authService, cardRepository, merchantRepository, transactionRepository))
                .build();
    }

    @Test
    @DisplayName("POST /transactions authorizes successfully")
    void shouldAuthorizeTransaction() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.update(card);
        Merchant merchant = saveMerchant(Category.FOOD);

        TransactionRequest request = new TransactionRequest(card.getId(), merchant.getId(), new BigDecimal("50.00"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.authorizationCode").isNotEmpty());
    }

    @Test
    @DisplayName("POST /transactions denied for insufficient balance")
    void shouldDenyForInsufficientBalance() throws Exception {
        Card card = saveCard();
        Merchant merchant = saveMerchant(Category.FOOD);

        TransactionRequest request = new TransactionRequest(card.getId(), merchant.getId(), new BigDecimal("50.00"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DENIED"))
                .andExpect(jsonPath("$.rejectionReason").value("INSUFFICIENT_BALANCE"));
    }

    @Test
    @DisplayName("POST /transactions returns 404 for invalid card")
    void shouldReturn404ForInvalidCard() throws Exception {
        Merchant merchant = saveMerchant(Category.FOOD);
        TransactionRequest request = new TransactionRequest("nonexistent", merchant.getId(), new BigDecimal("50.00"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /transactions returns 404 for invalid merchant")
    void shouldReturn404ForInvalidMerchant() throws Exception {
        Card card = saveCard();
        TransactionRequest request = new TransactionRequest(card.getId(), "nonexistent", new BigDecimal("50.00"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    private Card saveCard() {
        Card card = new Card(java.util.UUID.randomUUID().toString(), "1234567890123456", "John Doe");
        cardRepository.save(card);
        return card;
    }

    private Merchant saveMerchant(Category category) {
        Merchant merchant = new Merchant(java.util.UUID.randomUUID().toString(), "Store", category);
        merchantRepository.save(merchant);
        return merchant;
    }
}
