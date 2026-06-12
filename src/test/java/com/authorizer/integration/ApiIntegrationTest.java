package com.authorizer.integration;

import com.authorizer.api.dto.*;
import com.authorizer.domain.CardStatus;
import com.authorizer.domain.Category;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static String cardId;
    private static String merchantId;

    @Test
    @Order(1)
    @DisplayName("POST /cards integration")
    void shouldRegisterCard() throws Exception {
        CardRegistrationRequest request = new CardRegistrationRequest("1111222233334444", "Integration User");

        String response = mockMvc.perform(post("/cards")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();

        CardResponse cardResponse = objectMapper.readValue(response, CardResponse.class);
        cardId = cardResponse.id();
    }

    @Test
    @Order(2)
    @DisplayName("POST /cards/{cardId}/balance integration")
    void shouldAddBalance() throws Exception {
        BalanceAdditionRequest request = new BalanceAdditionRequest(Category.FOOD, new BigDecimal("500.00"));

        mockMvc.perform(post("/cards/{cardId}/balance", cardId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.amount").value(500.00));
    }

    @Test
    @Order(3)
    @DisplayName("GET /cards/{cardId}/balance/{category} integration")
    void shouldQueryBalance() throws Exception {
        mockMvc.perform(get("/cards/{cardId}/balance/{category}", cardId, "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(500.00));
    }

    @Test
    @Order(4)
    @DisplayName("POST /merchants integration")
    void shouldRegisterMerchant() throws Exception {
        MerchantRegistrationRequest request = new MerchantRegistrationRequest("Integration Store", Category.FOOD);

        String response = mockMvc.perform(post("/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andReturn().getResponse().getContentAsString();

        MerchantResponse merchantResponse = objectMapper.readValue(response, MerchantResponse.class);
        merchantId = merchantResponse.id();
    }

    @Test
    @Order(5)
    @DisplayName("POST /transactions integration")
    void shouldAuthorizeTransaction() throws Exception {
        TransactionRequest request = new TransactionRequest(cardId, merchantId, new BigDecimal("100.00"));

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.authorizationCode").isNotEmpty());
    }

    @Test
    @Order(6)
    @DisplayName("GET /cards/{cardId}/transactions integration")
    void shouldGetTransactionHistory() throws Exception {
        mockMvc.perform(get("/cards/{cardId}/transactions", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").isArray())
                .andExpect(jsonPath("$.transactions[0].status").value("APPROVED"));
    }

    @Test
    @Order(7)
    @DisplayName("PUT /cards/{cardId}/status integration")
    void shouldUpdateCardStatus() throws Exception {
        CardStatusUpdateRequest request = new CardStatusUpdateRequest(CardStatus.INACTIVE);

        mockMvc.perform(put("/cards/{cardId}/status", cardId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    @Order(8)
    @DisplayName("GET /cards/{cardId} integration")
    void shouldGetCardDetails() throws Exception {
        mockMvc.perform(get("/cards/{cardId}", cardId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cardId))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }
}
