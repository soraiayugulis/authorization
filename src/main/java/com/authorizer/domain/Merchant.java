package com.authorizer.domain;

import java.time.LocalDateTime;

public class Merchant {

    private final String id;
    private final String name;
    private final Category category;
    private MerchantStatus status;
    private final LocalDateTime createdAt;

    public Merchant(String id, String name, Category category) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Merchant name must not be blank");
        }
        this.id = id;
        this.name = name;
        this.category = category;
        this.status = MerchantStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Category getCategory() {
        return category;
    }

    public MerchantStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void deactivate() {
        this.status = MerchantStatus.INACTIVE;
    }

    public boolean isActive() {
        return this.status == MerchantStatus.ACTIVE;
    }
}
