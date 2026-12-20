package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;


public record ListTransactionsQuery(PeriodQuery period, TransactionType type, PageQuery pageQuery) {

    public ListTransactionsQuery {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(pageQuery, "pageQuery");
    }
}
