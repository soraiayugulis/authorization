package com.authorizer.api.dto;

import com.authorizer.domain.CardStatus;
import jakarta.validation.constraints.NotNull;

public record CardStatusUpdateRequest(@NotNull CardStatus status) {}
