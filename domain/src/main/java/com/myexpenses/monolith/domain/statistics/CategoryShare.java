package com.myexpenses.monolith.domain.statistics;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.util.Objects;

public record CategoryShare(Category category, Money amount, BigDecimal percentage) {

    public CategoryShare {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(percentage, "percentage");
    }
}
