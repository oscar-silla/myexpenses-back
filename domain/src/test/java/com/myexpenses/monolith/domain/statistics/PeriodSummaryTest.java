package com.myexpenses.monolith.domain.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PeriodSummaryTest {

    private static final DateRange RANGE = new DateRange(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31));

    private static Money m(String v) {
        return Money.eur(new BigDecimal(v));
    }

    @Test
    void balanceIsIncomeMinusExpense() {
        PeriodSummary s = PeriodSummary.create(RANGE,
                Map.of(TransactionType.INCOME, m("3420.00"), TransactionType.EXPENSE, m("1645.80")));
        assertThat(s.totalIncome()).isEqualTo(m("3420.00"));
        assertThat(s.totalExpense()).isEqualTo(m("1645.80"));
        assertThat(s.balance()).isEqualTo(m("1774.20"));
        assertThat(s.range()).isEqualTo(RANGE);
    }

    @Test
    void missingTypesAreZero() {
        PeriodSummary empty = PeriodSummary.create(RANGE, Map.of());
        assertThat(empty.totalIncome()).isEqualTo(m("0.00"));
        assertThat(empty.totalExpense()).isEqualTo(m("0.00"));
        assertThat(empty.balance()).isEqualTo(m("0.00"));

        PeriodSummary onlyExpense = PeriodSummary.create(RANGE, Map.of(TransactionType.EXPENSE, m("10")));
        assertThat(onlyExpense.balance()).isEqualTo(m("-10.00"));
    }

    @Test
    void nullRangeRejected() {
        assertThatThrownBy(() -> PeriodSummary.create(null, Map.of())).isInstanceOf(NullPointerException.class);
    }
}
