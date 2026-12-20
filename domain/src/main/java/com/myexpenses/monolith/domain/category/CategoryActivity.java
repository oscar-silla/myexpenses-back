package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.shared.Money;
import java.util.Objects;

public record CategoryActivity(Category category, long transactionCount, Money total) {

    public CategoryActivity {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(total, "total");
        if (transactionCount < 0) {
            throw new IllegalArgumentException("transactionCount must not be negative");
        }
    }
}
