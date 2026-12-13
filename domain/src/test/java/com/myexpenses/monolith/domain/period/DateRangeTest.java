package com.myexpenses.monolith.domain.period;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import java.time.LocalDate;
import java.time.YearMonth;
import org.junit.jupiter.api.Test;

class DateRangeTest {

    @Test
    void fromAfterToIsRejected() {
        assertThatThrownBy(() -> new DateRange(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 1)))
                .isInstanceOf(InvalidPeriodException.class)
                .hasMessage("from must be before or equal to to");
    }

    @Test
    void sameDayIsOneDay() {
        LocalDate d = LocalDate.of(2026, 3, 1);
        assertThat(new DateRange(d, d).days()).isEqualTo(1);
    }

    @Test
    void ofMonthCoversWholeMonths() {
        assertThat(DateRange.ofMonth(YearMonth.of(2026, 1)))
                .isEqualTo(new DateRange(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31)));
        assertThat(DateRange.ofMonth(YearMonth.of(2026, 2)).to()).isEqualTo(LocalDate.of(2026, 2, 28));
        assertThat(DateRange.ofMonth(YearMonth.of(2028, 2)).to()).isEqualTo(LocalDate.of(2028, 2, 29));
        assertThat(DateRange.ofMonth(YearMonth.of(2028, 2)).days()).isEqualTo(29);
        assertThat(DateRange.ofMonth(YearMonth.of(2026, 4)).days()).isEqualTo(30);
    }
}
