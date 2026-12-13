package com.myexpenses.monolith.domain.period;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

import com.myexpenses.monolith.domain.exception.InvalidPeriodException;

/** Inclusive date range; from <= to. */
public record DateRange(LocalDate from, LocalDate to) {

    public DateRange {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (from.isAfter(to)) {
            throw new InvalidPeriodException("from must be before or equal to to");
        }
    }

    public static DateRange ofMonth(YearMonth month) {
        Objects.requireNonNull(month, "month");
        return new DateRange(month.atDay(1), month.atEndOfMonth());
    }

    /** Number of days, both ends included. */
    public long days() {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }
}
