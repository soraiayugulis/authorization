package com.authorizer.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CardRegistrationRequest(
        @NotBlank @Pattern(regexp = "\\d{16}") String number,
        @NotBlank String holderName
) {}
