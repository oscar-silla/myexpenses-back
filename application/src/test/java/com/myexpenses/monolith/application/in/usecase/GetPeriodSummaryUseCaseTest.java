package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.statistics.PeriodSummary;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetPeriodSummaryUseCaseTest {

	@Mock
	TransactionStatisticsPersistencePort stats;

	private GetPeriodSummaryUseCase useCase() {
		return new GetPeriodSummaryUseCase(stats, DateRangeFactory.withDefaults(CLOCK));
	}

	@Test
	void computesBalanceAndRange() {
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 12));
		when(stats.sumByType(range)).thenReturn(Map.of(
				TransactionType.INCOME, eur("3420.00"), TransactionType.EXPENSE, eur("1645.80")));

		PeriodSummary s = useCase().getSummary(PeriodQuery.ofMonth(YearMonth.of(2026, 12)));

		assertThat(s.range()).isEqualTo(range);
		assertThat(s.totalIncome()).isEqualTo(eur("3420.00"));
		assertThat(s.totalExpense()).isEqualTo(eur("1645.80"));
		assertThat(s.balance()).isEqualTo(eur("1774.20"));
	}

	@Test
	void missingTypesAreZero() {
		when(stats.sumByType(DateRange.ofMonth(YearMonth.of(2026, 12)))).thenReturn(Map.of());

		PeriodSummary s = useCase().getSummary(PeriodQuery.empty());

		assertThat(s.totalIncome()).isEqualTo(eur("0.00"));
		assertThat(s.totalExpense()).isEqualTo(eur("0.00"));
		assertThat(s.balance()).isEqualTo(eur("0.00"));
	}

	@Test
	void invalidPeriodFailsWithoutTouchingPort() {
		assertThatThrownBy(() -> useCase().getSummary(new PeriodQuery(null, LocalDate.of(2026, 1, 1), null)))
				.isInstanceOf(InvalidPeriodException.class);
		verifyNoInteractions(stats);
	}
}
