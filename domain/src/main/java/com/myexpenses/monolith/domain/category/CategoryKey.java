package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;

public record CategoryKey(CategoryCode code, TransactionType type) {

    public CategoryKey {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(type, "type");
    }
}
