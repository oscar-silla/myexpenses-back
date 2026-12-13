package com.myexpenses.monolith.domain.category;

import java.util.Objects;

public record CategoryCode(String value) {

    public CategoryCode {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("Category code must not be blank");
        }
    }
}
