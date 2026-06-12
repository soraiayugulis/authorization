package com.authorizer.api.dto;

public record FeatureDisabledResponse(String error, String message) {
    public static FeatureDisabledResponse featureDisabled(String flagKey) {
        return new FeatureDisabledResponse(
                "FEATURE_DISABLED",
                "Feature flag '" + flagKey + "' is disabled"
        );
    }
}
