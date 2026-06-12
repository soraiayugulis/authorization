package com.authorizer.api.dto;

import com.authorizer.domain.CategoryStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class BalanceResponseTest {

    @Test
    void shouldIncludeCategoryStatusActiveInBalanceResponseWhenCategoryIsActive() {
        BalanceResponse response = new BalanceResponse(
                "FOOD",
                new BigDecimal("100.00"),
                LocalDateTime.now(),
                CategoryStatus.ACTIVE
        );

        assertThat(response.categoryStatus()).isEqualTo(CategoryStatus.ACTIVE);
    }

    @Test
    void shouldIncludeCategoryStatusInactiveInBalanceResponseWhenCategoryIsInactive() {
        BalanceResponse response = new BalanceResponse(
                "FOOD",
                new BigDecimal("100.00"),
                LocalDateTime.now(),
                CategoryStatus.INACTIVE
        );

        assertThat(response.categoryStatus()).isEqualTo(CategoryStatus.INACTIVE);
    }
}
