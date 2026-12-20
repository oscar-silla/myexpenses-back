package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;

/**
 * Query to list categories with activity.
 *
 * @param period period to aggregate
 * @param type   transaction type filter; nullable (null means no filter, both types)
 */
public record ListCategoriesQuery(PeriodQuery period, TransactionType type) {

    public ListCategoriesQuery {
        Objects.requireNonNull(period, "period");
    }
}
