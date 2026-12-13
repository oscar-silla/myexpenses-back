package com.myexpenses.monolith.domain.period;

import java.time.LocalDate;
import java.time.YearMonth;

/** Raw period input; all fields nullable. */
public record PeriodQuery(YearMonth yearMonth, LocalDate from, LocalDate to) {

    public static PeriodQuery empty() {
        return new PeriodQuery(null, null, null);
    }

    public static PeriodQuery ofMonth(YearMonth yearMonth) {
        return new PeriodQuery(yearMonth, null, null);
    }

    public static PeriodQuery ofRange(LocalDate from, LocalDate to) {
        return new PeriodQuery(null, from, to);
    }
}
