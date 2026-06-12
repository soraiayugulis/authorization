package com.authorizer.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryStatusTest {

    @Test
    void shouldHaveActiveValue() {
        assertThat(CategoryStatus.ACTIVE).isNotNull();
    }

    @Test
    void shouldHaveInactiveValue() {
        assertThat(CategoryStatus.INACTIVE).isNotNull();
    }

    @Test
    void shouldHaveExactlyTwoValues() {
        assertThat(CategoryStatus.values()).hasSize(2);
    }
}
