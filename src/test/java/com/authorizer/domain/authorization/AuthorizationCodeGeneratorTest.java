package com.authorizer.domain.authorization;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationCodeGeneratorTest {

    private AuthorizationCodeGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new AuthorizationCodeGenerator();
    }

    @Test
    @DisplayName("Authorization code is generated in correct format")
    void shouldGenerateCodeInCorrectFormat() {
        String code = generator.generate();

        assertThat(code).matches("[A-Z0-9]{4}-[A-Z0-9]{4}-[A-Z0-9]{4}");
    }

    @Test
    @DisplayName("Authorization code is 14 characters with hyphens")
    void shouldBe14CharactersWithHyphens() {
        String code = generator.generate();

        assertThat(code).hasSize(14);
        assertThat(code.chars().filter(c -> c == '-').count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Generated codes are unique")
    void shouldGenerateUniqueCodes() {
        Set<String> codes = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            codes.add(generator.generate());
        }

        assertThat(codes).hasSize(1000);
    }

    @Test
    @DisplayName("Code contains only alphanumeric characters and hyphens")
    void shouldContainOnlyAlphanumericAndHyphens() {
        String code = generator.generate();

        assertThat(code.replace("-", "")).isAlphanumeric();
    }
}
