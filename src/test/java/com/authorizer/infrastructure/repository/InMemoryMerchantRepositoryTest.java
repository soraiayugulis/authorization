package com.authorizer.infrastructure.repository;

import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.domain.Merchant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryMerchantRepositoryTest {

    private MerchantRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryMerchantRepository();
    }

    @Test
    @DisplayName("Merchant is saved and retrieved")
    void shouldSaveAndRetrieveMerchant() {
        Merchant merchant = new Merchant("1", "Supermarket", com.authorizer.domain.Category.FOOD);
        repository.save(merchant);

        Optional<Merchant> found = repository.findById("1");

        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Supermarket");
    }

    @Test
    @DisplayName("Merchant is updated correctly")
    void shouldUpdateMerchant() {
        Merchant merchant = new Merchant("1", "Supermarket", com.authorizer.domain.Category.FOOD);
        repository.save(merchant);

        merchant.deactivate();
        repository.update(merchant);

        Optional<Merchant> found = repository.findById("1");
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(com.authorizer.domain.MerchantStatus.INACTIVE);
    }

    @Test
    @DisplayName("Non-existent merchant returns empty")
    void shouldReturnEmptyForNonExistentMerchant() {
        assertThat(repository.findById("nonexistent")).isEmpty();
    }
}
