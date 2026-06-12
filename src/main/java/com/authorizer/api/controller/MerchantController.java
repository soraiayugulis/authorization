package com.authorizer.api.controller;

import com.authorizer.api.dto.*;
import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.domain.Merchant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@Tag(name = "Merchants", description = "Merchant registration endpoint")
public class MerchantController {

    private final MerchantRepository merchantRepository;

    public MerchantController(MerchantRepository merchantRepository) {
        this.merchantRepository = merchantRepository;
    }

    @Operation(summary = "Register a new merchant")
    @PostMapping("/merchants")
    public ResponseEntity<MerchantResponse> registerMerchant(@Valid @RequestBody MerchantRegistrationRequest request) {
        Merchant merchant = new Merchant(UUID.randomUUID().toString(), request.name(), request.category());
        merchantRepository.save(merchant);
        return ResponseEntity.ok(MerchantResponse.from(merchant));
    }
}
