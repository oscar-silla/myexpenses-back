package com.myexpenses.monolith.domain.period;

import java.time.Clock;
import java.time.YearMonth;

/** No parameters: current month according to the clock (and its zone). */
public final class CurrentMonthPeriodStrategy implements PeriodResolutionStrategy {

    @Override
    public boolean supports(PeriodQuery query) {
        return query.yearMonth() == null && query.from() == null && query.to() == null;
    }

    @Override
    public DateRange resolve(PeriodQuery query, Clock clock) {
        return DateRange.ofMonth(YearMonth.now(clock));
    }
}
