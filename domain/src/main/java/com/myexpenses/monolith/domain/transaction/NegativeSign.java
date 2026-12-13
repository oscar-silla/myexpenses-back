package com.myexpenses.monolith.domain.transaction;

import com.myexpenses.monolith.domain.shared.Money;

public final class NegativeSign implements AmountSign {

    @Override
    public Money apply(Money magnitude) {
        return magnitude.negate();
    }
}
