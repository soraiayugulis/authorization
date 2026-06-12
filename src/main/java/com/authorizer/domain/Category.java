package com.authorizer.domain;

import java.util.Collections;
import java.util.List;

public enum Category {
    FOOD,
    MEAL,
    TRANSPORTATION,
    CULTURE,
    PHARMACY,
    GENERAL;

    public List<Category> getFallbackChain() {
        if (this == MEAL) {
            return List.of(FOOD, GENERAL);
        }
        return Collections.emptyList();
    }
}
