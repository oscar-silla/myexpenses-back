package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.CLOCK;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.model.ListCategoriesQuery;
import com.myexpenses.monolith.application.out.port.CategoryQueryPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListCategoriesUseCaseTest {

	@Mock
	CategoryQueryPersistencePort port;

	@Test
	void returnsActivityOrderedIncomeFirstThenBySortOrder() {
		List<CategoryActivity> shuffled = new ArrayList<>(seed().stream()
				.map(c -> new CategoryActivity(c, 0, Money.eur(BigDecimal.ZERO))).toList());
		Collections.reverse(shuffled);
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 12));
		when(port.findWithActivity(range, null)).thenReturn(shuffled);

		List<CategoryActivity> result = new ListCategoriesUseCase(port, DateRangeFactory.withDefaults(CLOCK))
				.listCategories(new ListCategoriesQuery(PeriodQuery.ofMonth(YearMonth.of(2026, 12)), null));

		assertThat(result).extracting(a -> a.category().key().code().value())
				.containsExactly("SALARY", "FREELANCE", "INVESTMENTS",
						"HOUSING", "GROCERIES", "LEISURE", "TRANSPORT", "UTILITIES");
	}

	@Test
	void usesCurrentMonthWhenPeriodIsEmptyAndPassesTypeFilter() {
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 12));
		when(port.findWithActivity(range, TransactionType.EXPENSE)).thenReturn(List.of());

		List<CategoryActivity> result = new ListCategoriesUseCase(port, DateRangeFactory.withDefaults(CLOCK))
				.listCategories(new ListCategoriesQuery(PeriodQuery.empty(), TransactionType.EXPENSE));

		assertThat(result).isEmpty();
		verify(port).findWithActivity(range, TransactionType.EXPENSE);
	}

	@Test
	void nullTypeIsPassedToPortAsIs() {
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 12));
		when(port.findWithActivity(range, null)).thenReturn(List.of());

		new ListCategoriesUseCase(port, DateRangeFactory.withDefaults(CLOCK))
				.listCategories(new ListCategoriesQuery(PeriodQuery.ofMonth(YearMonth.of(2026, 12)), null));

		verify(port).findWithActivity(range, null);
	}

	@Test
	void incomeTypeIsPassedToPort() {
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 12));
		when(port.findWithActivity(range, TransactionType.INCOME)).thenReturn(List.of());

		new ListCategoriesUseCase(port, DateRangeFactory.withDefaults(CLOCK))
				.listCategories(new ListCategoriesQuery(PeriodQuery.ofMonth(YearMonth.of(2026, 12)), TransactionType.INCOME));

		verify(port).findWithActivity(range, TransactionType.INCOME);
	}
}
