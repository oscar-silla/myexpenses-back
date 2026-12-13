package com.myexpenses.monolith.domain.statistics;

import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.shared.Money;
import java.util.Objects;

public record CategoryTotal(CategoryCode code, Money amount) {

    public CategoryTotal {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(amount, "amount");
    }
}
