package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.domain.Category;
import com.authorizer.domain.Merchant;
import com.authorizer.infrastructure.repository.InMemoryMerchantRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MerchantControllerTest {

    private MockMvc mockMvc;
    private MerchantRepository merchantRepository;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        merchantRepository = new InMemoryMerchantRepository();
        objectMapper = new ObjectMapper();
        mockMvc = MockMvcBuilders
                .standaloneSetup(new MerchantController(merchantRepository))
                .build();
    }

    @Test
    @DisplayName("POST /merchants registers merchant successfully")
    void shouldRegisterMerchant() throws Exception {
        MerchantRegistrationRequest request = new MerchantRegistrationRequest("Supermarket", Category.FOOD);

        mockMvc.perform(post("/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Supermarket"))
                .andExpect(jsonPath("$.category").value("FOOD"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("POST /merchants returns 400 for empty name")
    void shouldReturn400ForEmptyName() throws Exception {
        MerchantRegistrationRequest request = new MerchantRegistrationRequest("", Category.FOOD);

        mockMvc.perform(post("/merchants")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
