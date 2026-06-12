package com.authorizer.application.repository;

import com.authorizer.domain.Merchant;

import java.util.Optional;

public interface MerchantRepository {
    Merchant save(Merchant merchant);
    Optional<Merchant> findById(String id);
    Merchant update(Merchant merchant);
}
