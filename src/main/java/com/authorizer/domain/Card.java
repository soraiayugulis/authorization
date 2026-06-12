package com.authorizer.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public class Card {

    private final String id;
    private final String number;
    private final String holderName;
    private CardStatus status;
    private final Map<Category, Balance> categories;
    private final Map<Category, CategoryStatus> categoryStatuses;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Card(String id, String number, String holderName) {
        validateCardNumber(number);
        validateHolderName(holderName);

        this.id = id;
        this.number = number;
        this.holderName = holderName;
        this.status = CardStatus.ACTIVE;
        this.categories = new EnumMap<>(Category.class);
        this.categoryStatuses = new EnumMap<>(Category.class);
        for (Category category : Category.values()) {
            this.categories.put(category, new Balance(BigDecimal.ZERO));
            this.categoryStatuses.put(category, CategoryStatus.ACTIVE);
        }
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    private void validateCardNumber(String number) {
        if (number == null || number.length() != 16) {
            throw new IllegalArgumentException("Card number must be exactly 16 digits");
        }
        if (!number.matches("\\d{16}")) {
            throw new IllegalArgumentException("Card number must contain only digits");
        }
    }

    private void validateHolderName(String holderName) {
        if (holderName == null || holderName.isBlank()) {
            throw new IllegalArgumentException("Holder name must not be blank");
        }
    }

    public String getId() {
        return id;
    }

    public String getNumber() {
        return number;
    }

    public String getHolderName() {
        return holderName;
    }

    public CardStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public Optional<Balance> getBalance(Category category) {
        return Optional.ofNullable(categories.get(category));
    }

    public void addBalance(Category category, BigDecimal amount) {
        Balance current = categories.get(category);
        categories.put(category, current.add(amount));
        this.updatedAt = LocalDateTime.now();
    }

    public void subtractBalance(Category category, BigDecimal amount) {
        Balance current = categories.get(category);
        categories.put(category, current.subtract(amount));
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivate() {
        this.status = CardStatus.INACTIVE;
        for (Category category : Category.values()) {
            this.categoryStatuses.put(category, CategoryStatus.INACTIVE);
        }
        this.updatedAt = LocalDateTime.now();
    }

    public void activate() {
        this.status = CardStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return this.status == CardStatus.ACTIVE;
    }

    public CategoryStatus getCategoryStatus(Category category) {
        return categoryStatuses.get(category);
    }

    public void activateCategory(Category category) {
        categoryStatuses.put(category, CategoryStatus.ACTIVE);
        this.updatedAt = LocalDateTime.now();
    }

    public void deactivateCategory(Category category) {
        categoryStatuses.put(category, CategoryStatus.INACTIVE);
        this.updatedAt = LocalDateTime.now();
    }
}
