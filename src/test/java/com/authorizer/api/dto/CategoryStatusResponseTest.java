package com.authorizer.api.dto;

import com.authorizer.domain.Category;
import com.authorizer.domain.CategoryStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryStatusResponseTest {

    @Test
    void shouldCreateResponseFromCategoryAndStatus() {
        CategoryStatusResponse response = CategoryStatusResponse.from(Category.FOOD, CategoryStatus.ACTIVE);

        assertThat(response.category()).isEqualTo("FOOD");
        assertThat(response.status()).isEqualTo(CategoryStatus.ACTIVE);
    }
}
