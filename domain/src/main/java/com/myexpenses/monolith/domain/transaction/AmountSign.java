package com.myexpenses.monolith.domain.transaction;

import com.myexpenses.monolith.domain.shared.Money;

public interface AmountSign {

    Money apply(Money magnitude);
}
