package com.authorizer.infrastructure.featureflag;

import io.architecture.featureflag.core.FeatureFlagClient;
import io.architecture.featureflag.core.FeatureFlagContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FakeFeatureFlagClientTest {

    private FakeFeatureFlagClient client;

    @BeforeEach
    void setUp() {
        client = new FakeFeatureFlagClient();
    }

    @Test
    void shouldReturnFalseByDefault() {
        boolean result = client.isActive("ft-categories-on-off", null);
        assertThat(result).isFalse();
    }

    @Test
    void shouldReturnTrueWhenFlagIsSetToTrue() {
        client.setFlag("ft-categories-on-off", true);
        boolean result = client.isActive("ft-categories-on-off", null);
        assertThat(result).isTrue();
    }

    @Test
    void shouldReturnFalseWhenFlagIsSetToFalse() {
        client.setFlag("ft-categories-on-off", false);
        boolean result = client.isActive("ft-categories-on-off", null);
        assertThat(result).isFalse();
    }

    @Test
    void shouldReturnFalseForUnknownFlag() {
        boolean result = client.isActive("unknown-flag", null);
        assertThat(result).isFalse();
    }
}
