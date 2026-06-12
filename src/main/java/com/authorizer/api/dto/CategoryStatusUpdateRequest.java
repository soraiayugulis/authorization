package com.authorizer.api.dto;

import com.authorizer.domain.CategoryStatus;
import jakarta.validation.constraints.NotNull;

public record CategoryStatusUpdateRequest(@NotNull CategoryStatus status) {
}
