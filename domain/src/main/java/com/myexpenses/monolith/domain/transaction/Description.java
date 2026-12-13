package com.myexpenses.monolith.domain.transaction;

import com.myexpenses.monolith.domain.exception.InvalidDescriptionException;

public record Description(String value) {

    public static final int MAX_LENGTH = 60;

    public Description {
        if (value == null) {
            throw new InvalidDescriptionException("Description is required");
        }
        value = value.trim();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidDescriptionException("Description must have between 1 and " + MAX_LENGTH + " characters");
        }
    }
}
