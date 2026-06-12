package com.authorizer.infrastructure.featureflag;

import io.architecture.featureflag.core.FeatureFlagClient;
import io.architecture.featureflag.core.FeatureFlagContext;

import java.util.HashMap;
import java.util.Map;

public class FakeFeatureFlagClient implements FeatureFlagClient {

    private final Map<String, Boolean> flags = new HashMap<>();

    public void setFlag(String key, boolean value) {
        flags.put(key, value);
    }

    @Override
    public boolean isActive(String flagKey, FeatureFlagContext context) {
        return flags.getOrDefault(flagKey, false);
    }
}
