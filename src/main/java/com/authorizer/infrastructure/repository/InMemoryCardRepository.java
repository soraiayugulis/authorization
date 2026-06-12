package com.authorizer.infrastructure.repository;

import com.authorizer.application.repository.CardRepository;
import com.authorizer.domain.Card;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryCardRepository implements CardRepository {

    private final Map<String, Card> store = new ConcurrentHashMap<>();

    @Override
    public Card save(Card card) {
        store.put(card.getId(), card);
        return card;
    }

    @Override
    public Optional<Card> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Card> findByNumber(String number) {
        return store.values().stream()
                .filter(card -> card.getNumber().equals(number))
                .findFirst();
    }

    @Override
    public Card update(Card card) {
        store.put(card.getId(), card);
        return card;
    }

    @Override
    public void delete(String id) {
        store.remove(id);
    }
}
