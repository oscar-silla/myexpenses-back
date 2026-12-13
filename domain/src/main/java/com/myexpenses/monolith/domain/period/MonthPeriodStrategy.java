package com.myexpenses.monolith.domain.period;

import java.time.Clock;

public final class MonthPeriodStrategy implements PeriodResolutionStrategy {

    @Override
    public boolean supports(PeriodQuery query) {
        return query.yearMonth() != null && query.from() == null && query.to() == null;
    }

    @Override
    public DateRange resolve(PeriodQuery query, Clock clock) {
        return DateRange.ofMonth(query.yearMonth());
    }
}
