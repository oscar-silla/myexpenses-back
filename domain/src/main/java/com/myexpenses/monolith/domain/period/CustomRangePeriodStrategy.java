package com.myexpenses.monolith.domain.period;

import java.time.Clock;

import com.myexpenses.monolith.domain.exception.InvalidPeriodException;

public final class CustomRangePeriodStrategy implements PeriodResolutionStrategy {

    static final long MAX_DAYS = 366;

    @Override
    public boolean supports(PeriodQuery query) {
        return query.yearMonth() == null && query.from() != null && query.to() != null;
    }

    @Override
    public DateRange resolve(PeriodQuery query, Clock clock) {
        DateRange range = new DateRange(query.from(), query.to());
        if (range.days() > MAX_DAYS) {
            throw new InvalidPeriodException("date range must not exceed " + MAX_DAYS + " days");
        }
        return range;
    }
}
