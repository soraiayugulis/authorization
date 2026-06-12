package com.authorizer;

import com.authorizer.infrastructure.featureflag.FeatureFlagTestConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
@Import(FeatureFlagTestConfiguration.class)
public abstract class BaseIntegrationTest {
}
