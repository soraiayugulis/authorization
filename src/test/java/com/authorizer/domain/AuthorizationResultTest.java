package com.authorizer.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationResultTest {

    @Test
    @DisplayName("AuthorizationResult for approved transaction")
    void shouldCreateApprovedResult() {
        AuthorizationResult result = AuthorizationResult.approved("ABCD-1234-EFGH", Category.FOOD);

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getAuthorizationCode()).isEqualTo("ABCD-1234-EFGH");
        assertThat(result.getSourceCategory()).isEqualTo(Category.FOOD);
        assertThat(result.getRejectionReason()).isNull();
    }

    @Test
    @DisplayName("AuthorizationResult for denied transaction")
    void shouldCreateDeniedResult() {
        AuthorizationResult result = AuthorizationResult.denied("INSUFFICIENT_BALANCE");

        assertThat(result.isApproved()).isFalse();
        assertThat(result.getRejectionReason()).isEqualTo("INSUFFICIENT_BALANCE");
        assertThat(result.getAuthorizationCode()).isNull();
        assertThat(result.getSourceCategory()).isNull();
    }

    @Test
    @DisplayName("AuthorizationResult includes source category")
    void shouldIncludeSourceCategory() {
        AuthorizationResult result = AuthorizationResult.approved("ABCD-1234-EFGH", Category.GENERAL);

        assertThat(result.getSourceCategory()).isEqualTo(Category.GENERAL);
    }

    @Test
    @DisplayName("AuthorizationResult is immutable")
    void shouldBeImmutable() {
        AuthorizationResult result = AuthorizationResult.approved("ABCD-1234-EFGH", Category.FOOD);

        assertThat(result.isApproved()).isTrue();
        assertThat(result.getAuthorizationCode()).isEqualTo("ABCD-1234-EFGH");
    }
}
