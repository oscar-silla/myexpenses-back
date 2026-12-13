package com.myexpenses.monolith.domain.category;

import java.util.Objects;
import java.util.regex.Pattern;

public record HexColor(String value) {

    private static final Pattern FORMAT = Pattern.compile("^#[0-9A-F]{6}$");

    public HexColor {
        Objects.requireNonNull(value, "value");
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid hex color: " + value);
        }
    }
}
