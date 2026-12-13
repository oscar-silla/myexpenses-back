package com.myexpenses.monolith.domain.period;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import com.myexpenses.monolith.domain.exception.InvalidPeriodException;

public final class DateRangeFactory {

    private final List<PeriodResolutionStrategy> strategies;
    private final Clock clock;

    public DateRangeFactory(List<PeriodResolutionStrategy> strategies, Clock clock) {
        this.strategies = List.copyOf(Objects.requireNonNull(strategies, "strategies"));
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public static DateRangeFactory withDefaults(Clock clock) {
        return new DateRangeFactory(List.of(
                new MonthPeriodStrategy(),
                new CustomRangePeriodStrategy(),
                new CurrentMonthPeriodStrategy()), clock);
    }

    public DateRange create(PeriodQuery query) {
        Objects.requireNonNull(query, "query");
        rejectAmbiguous(query);
        List<PeriodResolutionStrategy> matching = strategies.stream()
                .filter(s -> s.supports(query))
                .toList();
        if (matching.size() != 1) {
            throw new InvalidPeriodException("unsupported period combination");
        }
        return matching.getFirst().resolve(query, clock);
    }

    private static void rejectAmbiguous(PeriodQuery query) {
        boolean hasRangePart = query.from() != null || query.to() != null;
        if (query.yearMonth() != null && hasRangePart) {
            throw new InvalidPeriodException("yearMonth and from/to are mutually exclusive");
        }
        if (hasRangePart && (query.from() == null || query.to() == null)) {
            throw new InvalidPeriodException("from and to must be provided together");
        }
    }
}
