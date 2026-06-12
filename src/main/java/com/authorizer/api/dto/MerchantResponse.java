package com.authorizer.api.dto;

import com.authorizer.domain.Category;
import com.authorizer.domain.Merchant;
import com.authorizer.domain.MerchantStatus;

import java.time.LocalDateTime;

public record MerchantResponse(
        String id,
        String name,
        Category category,
        MerchantStatus status,
        LocalDateTime createdAt
) {
    public static MerchantResponse from(Merchant merchant) {
        return new MerchantResponse(
                merchant.getId(),
                merchant.getName(),
                merchant.getCategory(),
                merchant.getStatus(),
                merchant.getCreatedAt()
        );
    }
}
