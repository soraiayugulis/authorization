package com.authorizer.api.dto;

import com.authorizer.domain.Transaction;
import com.authorizer.domain.TransactionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(
        String id,
        String cardId,
        String merchantId,
        BigDecimal amount,
        String category,
        String sourceCategory,
        TransactionStatus status,
        String authorizationCode,
        String rejectionReason,
        LocalDateTime createdAt
) {
    public static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getCardId(),
                tx.getMerchantId(),
                tx.getAmount(),
                tx.getCategory() != null ? tx.getCategory().name() : null,
                tx.getSourceCategory() != null ? tx.getSourceCategory().name() : null,
                tx.getStatus(),
                tx.getAuthorizationCode(),
                tx.getRejectionReason(),
                tx.getCreatedAt()
        );
    }
}
