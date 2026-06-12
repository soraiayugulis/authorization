package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.CardRepository;
import com.authorizer.application.repository.TransactionRepository;
import com.authorizer.domain.*;
import com.authorizer.infrastructure.featureflag.FakeFeatureFlagClient;
import com.authorizer.infrastructure.repository.InMemoryCardRepository;
import com.authorizer.infrastructure.repository.InMemoryTransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CardControllerTest {

    private MockMvc mockMvc;
    private CardRepository cardRepository;
    private TransactionRepository transactionRepository;
    private ObjectMapper objectMapper;
    private FakeFeatureFlagClient featureFlagClient;

    @BeforeEach
    void setUp() {
        cardRepository = new InMemoryCardRepository();
        transactionRepository = new InMemoryTransactionRepository();
        featureFlagClient = new FakeFeatureFlagClient();
        featureFlagClient.setFlag("ft-categories-on-off", true);
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CardController(cardRepository, transactionRepository, featureFlagClient))
                .build();
    }

    @Test
    @DisplayName("POST /cards registers card successfully")
    void shouldRegisterCard() throws Exception {
        CardRegistrationRequest request = new CardRegistrationRequest("1234567890123456", "John Doe");

        mockMvc.perform(post("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.number").value("1234567890123456"))
                .andExpect(jsonPath("$.holderName").value("John Doe"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("POST /cards returns 400 for invalid card number")
    void shouldReturn400ForInvalidCardNumber() throws Exception {
        CardRegistrationRequest request = new CardRegistrationRequest("123", "John Doe");

        mockMvc.perform(post("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /cards/{cardId}/balance adds balance successfully")
    void shouldAddBalance() throws Exception {
        Card card = saveCard();
        BalanceAdditionRequest request = new BalanceAdditionRequest(Category.FOOD, new BigDecimal("100.00"));

        mockMvc.perform(post("/cards/{cardId}/balance", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.amount").value(100.00));
    }

    @Test
    @DisplayName("POST /cards/{cardId}/balance returns 404 for invalid card")
    void shouldReturn404ForBalanceAdditionToInvalidCard() throws Exception {
        BalanceAdditionRequest request = new BalanceAdditionRequest(Category.FOOD, new BigDecimal("100.00"));

        mockMvc.perform(post("/cards/{cardId}/balance", "nonexistent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /cards/{cardId}/balance/{category} returns balance")
    void shouldQueryBalance() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("50.00"));
        cardRepository.update(card);

        mockMvc.perform(get("/cards/{cardId}/balance/{category}", card.getId(), "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.amount").value(50.00));
    }

    @Test
    @DisplayName("GET /cards/{cardId}/balance/{category} returns 404 for invalid card")
    void shouldReturn404ForBalanceQueryInvalidCard() throws Exception {
        mockMvc.perform(get("/cards/{cardId}/balance/{category}", "nonexistent", "FOOD"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /cards/{cardId}/transactions returns transaction history")
    void shouldReturnTransactionHistory() throws Exception {
        Card card = saveCard();
        Transaction tx = new Transaction("tx-1", card.getId(), "merchant-1",
                new BigDecimal("50.00"), Category.FOOD, Category.FOOD,
                TransactionStatus.APPROVED, "CODE-1234-5678", null);
        transactionRepository.save(tx);

        mockMvc.perform(get("/cards/{cardId}/transactions", card.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").isArray())
                .andExpect(jsonPath("$.transactions[0].id").value("tx-1"));
    }

    @Test
    @DisplayName("GET /cards/{cardId}/transactions returns 404 for invalid card")
    void shouldReturn404ForTransactionHistoryInvalidCard() throws Exception {
        mockMvc.perform(get("/cards/{cardId}/transactions", "nonexistent"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status updates card status")
    void shouldUpdateCardStatus() throws Exception {
        Card card = saveCard();
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status returns 404 for invalid card")
    void shouldReturn404ForStatusUpdateInvalidCard() throws Exception {
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", "nonexistent")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status activates card when status is ACTIVE")
    void shouldActivateCardWhenStatusIsActive() throws Exception {
        Card card = saveCard();
        card.deactivate();
        cardRepository.update(card);
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.ACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status cascades all categories to INACTIVE when card is deactivated")
    void shouldCascadeAllCategoriesToInactiveWhenCardIsDeactivated() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.update(card);
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        Card updatedCard = cardRepository.findById(card.getId()).orElseThrow();
        assertThat(updatedCard.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.INACTIVE);
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status does not restore category statuses when card is reactivated")
    void shouldNotRestoreCategoryStatusesWhenCardIsReactivated() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        card.deactivate();
        cardRepository.update(card);
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.ACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        Card updatedCard = cardRepository.findById(card.getId()).orElseThrow();
        assertThat(updatedCard.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.INACTIVE);
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status returns 200 when activating already active card")
    void shouldReturn200WhenActivatingAlreadyActiveCard() throws Exception {
        Card card = saveCard();
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.ACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status returns 503 when flag is disabled")
    void shouldReturn503WhenFlagIsDisabled() throws Exception {
        Card card = saveCard();
        featureFlagClient.setFlag("ft-categories-on-off", false);
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.ACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("FEATURE_DISABLED"));
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/status returns 200 when deactivating already inactive card")
    void shouldReturn200WhenDeactivatingAlreadyInactiveCard() throws Exception {
        Card card = saveCard();
        card.deactivate();
        cardRepository.update(card);
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", card.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status deactivates category when flag is enabled")
    void shouldDeactivateCategoryWhenFlagIsEnabled() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.update(card);
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", card.getId(), "FOOD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        Card updatedCard = cardRepository.findById(card.getId()).orElseThrow();
        assertThat(updatedCard.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.INACTIVE);
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status activates category when flag is enabled")
    void shouldActivateCategoryWhenFlagIsEnabled() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        card.deactivateCategory(Category.FOOD);
        cardRepository.update(card);
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.ACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", card.getId(), "FOOD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        Card updatedCard = cardRepository.findById(card.getId()).orElseThrow();
        assertThat(updatedCard.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.ACTIVE);
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status returns 503 when flag is disabled")
    void shouldReturn503WhenFlagIsDisabledOnCategoryStatus() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.update(card);
        featureFlagClient.setFlag("ft-categories-on-off", false);
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", card.getId(), "FOOD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error").value("FEATURE_DISABLED"));
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status returns 404 when card does not exist")
    void shouldReturn404WhenCardDoesNotExistOnCategoryStatus() throws Exception {
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", "nonexistent", "FOOD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status returns 400 when category is invalid")
    void shouldReturn400WhenCategoryIsInvalid() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.update(card);
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", card.getId(), "INVALID")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status returns 400 when category not registered on card")
    void shouldReturn400WhenCategoryNotRegisteredOnCard() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        cardRepository.update(card);
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", card.getId(), "MEAL")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /cards/{cardId}/categories/{category}/status returns 200 without change when category already has requested status")
    void shouldReturn200WithoutChangeWhenCategoryAlreadyHasRequestedStatus() throws Exception {
        Card card = saveCard();
        card.addBalance(Category.FOOD, new BigDecimal("100.00"));
        card.deactivateCategory(Category.FOOD);
        cardRepository.update(card);
        CategoryStatusUpdateRequest request = new CategoryStatusUpdateRequest(CategoryStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/categories/{category}/status", card.getId(), "FOOD")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        Card updatedCard = cardRepository.findById(card.getId()).orElseThrow();
        assertThat(updatedCard.getCategoryStatus(Category.FOOD)).isEqualTo(CategoryStatus.INACTIVE);
    }

    @Test
    @DisplayName("GET /cards/{cardId} returns card details")
    void shouldReturnCardDetails() throws Exception {
        Card card = saveCard();

        mockMvc.perform(get("/cards/{cardId}", card.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(card.getId()))
                .andExpect(jsonPath("$.number").value("1234567890123456"));
    }

    @Test
    @DisplayName("GET /cards/{cardId} returns 404 for invalid card")
    void shouldReturn404ForCardDetailsInvalidCard() throws Exception {
        mockMvc.perform(get("/cards/{cardId}", "nonexistent"))
                .andExpect(status().isNotFound());
    }

    private Card saveCard() {
        Card card = new Card(UUID.randomUUID().toString(), "1234567890123456", "John Doe");
        cardRepository.save(card);
        return card;
    }
}
