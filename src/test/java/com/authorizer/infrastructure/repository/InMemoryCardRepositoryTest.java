package com.authorizer.infrastructure.repository;

import com.authorizer.application.repository.CardRepository;
import com.authorizer.domain.Card;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryCardRepositoryTest {

    private CardRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryCardRepository();
    }

    @Test
    @DisplayName("Card is saved and retrieved")
    void shouldSaveAndRetrieveCard() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        repository.save(card);

        Optional<Card> found = repository.findById("1");

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo("1");
    }

    @Test
    @DisplayName("Card is found by number")
    void shouldFindCardByNumber() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        repository.save(card);

        Optional<Card> found = repository.findByNumber("1234567890123456");

        assertThat(found).isPresent();
        assertThat(found.get().getNumber()).isEqualTo("1234567890123456");
    }

    @Test
    @DisplayName("Card is updated correctly")
    void shouldUpdateCard() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        repository.save(card);

        card.deactivate();
        repository.update(card);

        Optional<Card> found = repository.findById("1");
        assertThat(found).isPresent();
        assertThat(found.get().getStatus()).isEqualTo(com.authorizer.domain.CardStatus.INACTIVE);
    }

    @Test
    @DisplayName("Card is deleted correctly")
    void shouldDeleteCard() {
        Card card = new Card("1", "1234567890123456", "John Doe");
        repository.save(card);
        repository.delete("1");

        assertThat(repository.findById("1")).isEmpty();
    }

    @Test
    @DisplayName("Non-existent card returns empty")
    void shouldReturnEmptyForNonExistentCard() {
        assertThat(repository.findById("nonexistent")).isEmpty();
    }
}
