package com.authorizer.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Transaction {

    private final String id;
    private final String cardId;
    private final String merchantId;
    private final BigDecimal amount;
    private final Category category;
    private final Category sourceCategory;
    private final TransactionStatus status;
    private final String authorizationCode;
    private final String rejectionReason;
    private final LocalDateTime createdAt;

    public Transaction(String id, String cardId, String merchantId, BigDecimal amount,
                       Category category, Category sourceCategory, TransactionStatus status,
                       String authorizationCode, String rejectionReason) {
        this.id = id;
        this.cardId = cardId;
        this.merchantId = merchantId;
        this.amount = amount;
        this.category = category;
        this.sourceCategory = sourceCategory;
        this.status = status;
        this.authorizationCode = authorizationCode;
        this.rejectionReason = rejectionReason;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getCardId() {
        return cardId;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Category getCategory() {
        return category;
    }

    public Category getSourceCategory() {
        return sourceCategory;
    }

    public TransactionStatus getStatus() {
        return status;
    }

    public String getAuthorizationCode() {
        return authorizationCode;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
