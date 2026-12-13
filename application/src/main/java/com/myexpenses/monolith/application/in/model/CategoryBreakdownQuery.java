package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;
import java.util.Optional;

/** Empty {@code type} means all types. */
public record CategoryBreakdownQuery(PeriodQuery period, Optional<TransactionType> type) {

    public CategoryBreakdownQuery {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(type, "type");
    }
}
