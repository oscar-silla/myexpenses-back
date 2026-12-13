package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;
import java.util.Optional;

public record ListTransactionsQuery(PeriodQuery period, Optional<TransactionType> type, PageQuery pageQuery) {

    public ListTransactionsQuery {
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(pageQuery, "pageQuery");
    }
}
