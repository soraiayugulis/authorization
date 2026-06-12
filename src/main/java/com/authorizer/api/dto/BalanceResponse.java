package com.authorizer.api.dto;

import com.authorizer.domain.CategoryStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BalanceResponse(
        String category,
        BigDecimal amount,
        LocalDateTime lastUpdated,
        CategoryStatus categoryStatus
) {}
