package com.authorizer.api.dto;

import com.authorizer.domain.Category;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record BalanceAdditionRequest(
        @NotNull Category category,
        @NotNull @Positive BigDecimal amount
) {}
