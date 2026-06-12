package com.authorizer.application.repository;

import com.authorizer.domain.Card;

import java.util.Optional;

public interface CardRepository {
    Card save(Card card);
    Optional<Card> findById(String id);
    Optional<Card> findByNumber(String number);
    Card update(Card card);
    void delete(String id);
}
