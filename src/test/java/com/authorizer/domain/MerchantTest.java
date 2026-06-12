package com.authorizer.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MerchantTest {

    @Test
    @DisplayName("Merchant is created with valid data")
    void shouldCreateMerchantWithValidData() {
        Merchant merchant = new Merchant("1", "Supermarket", Category.FOOD);

        assertThat(merchant.getId()).isEqualTo("1");
        assertThat(merchant.getName()).isEqualTo("Supermarket");
        assertThat(merchant.getCategory()).isEqualTo(Category.FOOD);
        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.ACTIVE);
        assertThat(merchant.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Merchant rejects empty name")
    void shouldRejectEmptyName() {
        assertThatThrownBy(() -> new Merchant("1", "", Category.FOOD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Merchant name must not be blank");

        assertThatThrownBy(() -> new Merchant("1", null, Category.FOOD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Merchant name must not be blank");
    }

    @Test
    @DisplayName("Merchant is assigned to exactly one category")
    void shouldBeAssignedToExactlyOneCategory() {
        Merchant merchant = new Merchant("1", "Pharmacy", Category.PHARMACY);

        assertThat(merchant.getCategory()).isEqualTo(Category.PHARMACY);
    }

    @Test
    @DisplayName("Merchant status can be changed")
    void shouldChangeMerchantStatus() {
        Merchant merchant = new Merchant("1", "Supermarket", Category.FOOD);

        merchant.deactivate();

        assertThat(merchant.getStatus()).isEqualTo(MerchantStatus.INACTIVE);
    }
}
