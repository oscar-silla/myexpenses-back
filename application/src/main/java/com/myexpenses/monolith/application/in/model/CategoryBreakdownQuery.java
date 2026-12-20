package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;


public record CategoryBreakdownQuery(PeriodQuery period, TransactionType type) {

    public CategoryBreakdownQuery {
        Objects.requireNonNull(period, "period");
    }
}
