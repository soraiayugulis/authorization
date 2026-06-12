package com.authorizer.infrastructure.repository;

import com.authorizer.application.repository.MerchantRepository;
import com.authorizer.domain.Merchant;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryMerchantRepository implements MerchantRepository {

    private final Map<String, Merchant> store = new ConcurrentHashMap<>();

    @Override
    public Merchant save(Merchant merchant) {
        store.put(merchant.getId(), merchant);
        return merchant;
    }

    @Override
    public Optional<Merchant> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Merchant update(Merchant merchant) {
        store.put(merchant.getId(), merchant);
        return merchant;
    }
}
