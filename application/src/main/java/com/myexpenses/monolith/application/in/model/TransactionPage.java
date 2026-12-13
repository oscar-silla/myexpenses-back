package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.domain.period.DateRange;
import java.util.Objects;

public record TransactionPage(DateRange range, PageResult<TransactionView> page) {

    public TransactionPage {
        Objects.requireNonNull(range, "range");
        Objects.requireNonNull(page, "page");
    }
}
