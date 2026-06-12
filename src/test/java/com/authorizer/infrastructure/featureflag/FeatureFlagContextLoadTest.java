package com.authorizer.infrastructure.featureflag;

import io.architecture.featureflag.core.FeatureFlagClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ContextConfiguration(classes = FeatureFlagTestConfiguration.class)
class FeatureFlagContextLoadTest {

    @Autowired
    private FeatureFlagClient featureFlagClient;

    @Test
    void shouldLoadContextWithFakeFeatureFlagClient() {
        assertThat(featureFlagClient).isNotNull();
        assertThat(featureFlagClient).isInstanceOf(FakeFeatureFlagClient.class);
    }

    @Test
    void shouldLoadContextWithoutConfigCatSdkKey() {
        // Context should load without CONFIGCAT_SDK_KEY when FakeFeatureFlagClient is primary
        assertThat(featureFlagClient).isNotNull();
    }
}
