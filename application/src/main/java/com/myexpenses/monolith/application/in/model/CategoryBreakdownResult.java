package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.statistics.CategoryBreakdown;
import java.util.List;
import java.util.Objects;

/** One breakdown per requested transaction type, for the resolved range. */
public record CategoryBreakdownResult(DateRange range, List<CategoryBreakdown> breakdowns) {

    public CategoryBreakdownResult {
        Objects.requireNonNull(range, "range");
        breakdowns = List.copyOf(breakdowns);
    }
}
