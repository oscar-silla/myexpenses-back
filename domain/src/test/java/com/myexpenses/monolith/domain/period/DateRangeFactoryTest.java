package com.myexpenses.monolith.domain.period;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DateRangeFactoryTest {

    private static final Clock UTC_CLOCK = Clock.fixed(Instant.parse("2026-03-15T10:00:00Z"), ZoneOffset.UTC);
    private final DateRangeFactory factory = DateRangeFactory.withDefaults(UTC_CLOCK);

    private static LocalDate d(int y, int m, int day) {
        return LocalDate.of(y, m, day);
    }

    private void assertInvalid(PeriodQuery q, String message) {
        assertThatThrownBy(() -> factory.create(q))
                .isInstanceOfSatisfying(InvalidPeriodException.class, e -> {
                    assertThat(e.code()).isEqualTo("INVALID_PERIOD");
                    assertThat(e.getMessage()).isEqualTo(message);
                });
    }

    @Test
    void yearMonthOnly() {
        assertThat(factory.create(PeriodQuery.ofMonth(YearMonth.of(2026, 2))))
                .isEqualTo(new DateRange(d(2026, 2, 1), d(2026, 2, 28)));
        assertThat(factory.create(PeriodQuery.ofMonth(YearMonth.of(2028, 2))).to()).isEqualTo(d(2028, 2, 29));
    }

    @Test
    void fromAndTo() {
        assertThat(factory.create(PeriodQuery.ofRange(d(2026, 1, 10), d(2026, 2, 5))))
                .isEqualTo(new DateRange(d(2026, 1, 10), d(2026, 2, 5)));
    }

    @Test
    void emptyIsCurrentMonth() {
        assertThat(factory.create(PeriodQuery.empty()))
                .isEqualTo(new DateRange(d(2026, 3, 1), d(2026, 3, 31)));
    }

    @Test
    void emptyUsesClockZoneAtMonthChange() {
        Clock instant = Clock.fixed(Instant.parse("2026-03-31T23:30:00Z"), ZoneId.of("Europe/Madrid"));
        assertThat(DateRangeFactory.withDefaults(instant).create(PeriodQuery.empty()))
                .isEqualTo(new DateRange(d(2026, 4, 1), d(2026, 4, 30)));
        Clock utc = Clock.fixed(Instant.parse("2026-03-31T23:30:00Z"), ZoneOffset.UTC);
        assertThat(DateRangeFactory.withDefaults(utc).create(PeriodQuery.empty()).from()).isEqualTo(d(2026, 3, 1));
    }

    @Test
    void yearMonthWithRangeIsExclusive() {
        String msg = "yearMonth and from/to are mutually exclusive";
        assertInvalid(new PeriodQuery(YearMonth.of(2026, 1), d(2026, 1, 1), d(2026, 1, 2)), msg);
        assertInvalid(new PeriodQuery(YearMonth.of(2026, 1), d(2026, 1, 1), null), msg);
        assertInvalid(new PeriodQuery(YearMonth.of(2026, 1), null, d(2026, 1, 2)), msg);
    }

    @Test
    void onlyFromOrOnlyToIsRejected() {
        String msg = "from and to must be provided together";
        assertInvalid(new PeriodQuery(null, d(2026, 1, 1), null), msg);
        assertInvalid(new PeriodQuery(null, null, d(2026, 1, 1)), msg);
    }

    @Test
    void maxRange366DaysValid367Invalid() {
        DateRange ok = factory.create(PeriodQuery.ofRange(d(2024, 1, 1), d(2024, 12, 31)));
        assertThat(ok.days()).isEqualTo(366);
        assertInvalid(PeriodQuery.ofRange(d(2024, 1, 1), d(2025, 1, 1)), "date range must not exceed 366 days");
    }

    @Test
    void fromAfterToIsRejected() {
        assertThatThrownBy(() -> factory.create(PeriodQuery.ofRange(d(2026, 2, 2), d(2026, 2, 1))))
                .isInstanceOfSatisfying(InvalidPeriodException.class, e -> {
                    assertThat(e.code()).isEqualTo("INVALID_PERIOD");
                    assertThat(e.getMessage()).isEqualTo("from must be before or equal to to");
                });
    }

    @Test
    void strategiesSupportOnlyTheirCase() {
        assertThat(new MonthPeriodStrategy().supports(PeriodQuery.ofMonth(YearMonth.of(2026, 1)))).isTrue();
        assertThat(new MonthPeriodStrategy().supports(PeriodQuery.empty())).isFalse();
        assertThat(new CustomRangePeriodStrategy().supports(PeriodQuery.ofRange(d(2026, 1, 1), d(2026, 1, 2)))).isTrue();
        assertThat(new CustomRangePeriodStrategy().supports(PeriodQuery.empty())).isFalse();
        assertThat(new CurrentMonthPeriodStrategy().supports(PeriodQuery.empty())).isTrue();
        assertThat(new CurrentMonthPeriodStrategy().supports(PeriodQuery.ofMonth(YearMonth.of(2026, 1)))).isFalse();
    }
}
