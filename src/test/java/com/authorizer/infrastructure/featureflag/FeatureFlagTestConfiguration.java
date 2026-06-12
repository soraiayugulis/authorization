package com.authorizer.infrastructure.featureflag;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class FeatureFlagTestConfiguration {

    @Bean
    @Primary
    public FakeFeatureFlagClient fakeFeatureFlagClient() {
        return new FakeFeatureFlagClient();
    }
}
