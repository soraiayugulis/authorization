package com.authorizer.api.dto;

import com.authorizer.domain.Category;
import com.authorizer.domain.CategoryStatus;

public record CategoryStatusResponse(String category, CategoryStatus status) {
    public static CategoryStatusResponse from(Category category, CategoryStatus status) {
        return new CategoryStatusResponse(category.name(), status);
    }
}
