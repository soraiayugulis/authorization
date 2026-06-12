package com.authorizer.api.dto;

import com.authorizer.domain.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MerchantRegistrationRequest(
        @NotBlank String name,
        @NotNull Category category
) {}
