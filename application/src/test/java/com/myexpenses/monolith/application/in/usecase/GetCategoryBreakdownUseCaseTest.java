package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import com.myexpenses.monolith.application.in.model.CategoryBreakdownQuery;
import com.myexpenses.monolith.application.in.model.CategoryBreakdownResult;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.statistics.CategoryBreakdown;
import com.myexpenses.monolith.domain.statistics.CategoryShare;
import com.myexpenses.monolith.domain.statistics.CategoryTotal;
import com.myexpenses.monolith.domain.statistics.LargestRemainderPercentageAllocator;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetCategoryBreakdownUseCaseTest {

	static final DateRange DEC = DateRange.ofMonth(YearMonth.of(2026, 12));

	@Mock
	CategoryPersistencePort categoryPort;
	@Mock
	TransactionStatisticsPersistencePort stats;

	GetCategoryBreakdownUseCase useCase;

	@BeforeEach
	void setUp() {
		lenient().when(categoryPort.findAll()).thenReturn(seed());
		useCase = new GetCategoryBreakdownUseCase(new CategoryCatalogService(categoryPort), stats,
				DateRangeFactory.withDefaults(CLOCK), new LargestRemainderPercentageAllocator());
	}

	private static CategoryTotal t(String code, String amount) {
		return new CategoryTotal(code(code), eur(amount));
	}

	private void designData() {
		lenient().when(stats.sumByCategory(DEC, TransactionType.INCOME)).thenReturn(List.of(
				t("FREELANCE", "620.00"), t("SALARY", "2650.00"), t("INVESTMENTS", "150.00")));
		lenient().when(stats.sumByCategory(DEC, TransactionType.EXPENSE)).thenReturn(List.of(
				t("GROCERIES", "342.30"), t("HOUSING", "850.00"), t("UTILITIES", "128.50"),
				t("LEISURE", "230.00"), t("TRANSPORT", "95.00")));
	}

	@Test
	void withoutTypeReturnsBothBreakdowns() {
		designData();

		CategoryBreakdownResult r = useCase.getBreakdown(
				new CategoryBreakdownQuery(PeriodQuery.empty(), Optional.empty()));

		assertThat(r.range()).isEqualTo(DEC);
		assertThat(r.breakdowns()).hasSize(2);
		// Reported explicitly: actual order returned (TransactionType.values()).
		System.out.println("BREAKDOWN_ORDER=" + r.breakdowns().stream().map(CategoryBreakdown::type).toList());
		// OpenAPI contract expects INCOME first, then EXPENSE.
		assertThat(r.breakdowns()).extracting(CategoryBreakdown::type)
				.containsExactly(TransactionType.INCOME, TransactionType.EXPENSE);

		CategoryBreakdown income = r.breakdowns().stream()
				.filter(b -> b.type() == TransactionType.INCOME).findFirst().orElseThrow();
		CategoryBreakdown expense = r.breakdowns().stream()
				.filter(b -> b.type() == TransactionType.EXPENSE).findFirst().orElseThrow();
		assertThat(income.total()).isEqualTo(eur("3420.00"));
		assertThat(income.shares()).extracting(s -> s.category().key().code().value())
				.containsExactly("SALARY", "FREELANCE", "INVESTMENTS");
		assertThat(income.shares()).extracting(CategoryShare::amount)
				.containsExactly(eur("2650.00"), eur("620.00"), eur("150.00"));
		assertThat(expense.total()).isEqualTo(eur("1645.80"));
		assertThat(expense.shares()).extracting(s -> s.category().key().code().value())
				.containsExactly("HOUSING", "GROCERIES", "LEISURE", "UTILITIES", "TRANSPORT");
		assertThat(expense.shares()).extracting(CategoryShare::amount)
				.containsExactly(eur("850.00"), eur("342.30"), eur("230.00"), eur("128.50"), eur("95.00"));
		for (CategoryBreakdown b : r.breakdowns()) {
			BigDecimal sum = b.shares().stream().map(CategoryShare::percentage)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
			assertThat(sum).isEqualByComparingTo("100.0");
		}
	}

	@Test
	void withConcreteTypeReturnsOnlyThatOne() {
		designData();

		CategoryBreakdownResult r = useCase.getBreakdown(
				new CategoryBreakdownQuery(PeriodQuery.ofMonth(YearMonth.of(2026, 12)),
						Optional.of(TransactionType.EXPENSE)));

		assertThat(r.breakdowns()).hasSize(1);
		assertThat(r.breakdowns().getFirst().type()).isEqualTo(TransactionType.EXPENSE);
		verify(stats, never()).sumByCategory(any(), org.mockito.ArgumentMatchers.eq(TransactionType.INCOME));
	}

	@Test
	void zeroAmountCategoriesAreFiltered() {
		when(stats.sumByCategory(DEC, TransactionType.EXPENSE)).thenReturn(List.of(
				t("HOUSING", "100.00"), t("LEISURE", "0.00")));

		CategoryBreakdownResult r = useCase.getBreakdown(new CategoryBreakdownQuery(
				PeriodQuery.empty(), Optional.of(TransactionType.EXPENSE)));

		CategoryBreakdown b = r.breakdowns().getFirst();
		assertThat(b.shares()).hasSize(1);
		assertThat(b.shares().getFirst().percentage()).isEqualByComparingTo("100.0");
	}

	@Test
	void emptyDataGivesEmptyBreakdowns() {
		when(stats.sumByCategory(DEC, TransactionType.INCOME)).thenReturn(List.of());
		when(stats.sumByCategory(DEC, TransactionType.EXPENSE)).thenReturn(List.of());

		CategoryBreakdownResult r = useCase.getBreakdown(
				new CategoryBreakdownQuery(PeriodQuery.empty(), Optional.empty()));

		assertThat(r.breakdowns()).allSatisfy(b -> {
			assertThat(b.shares()).isEmpty();
			assertThat(b.total()).isEqualTo(eur("0.00"));
		});
	}

	@Test
	void invalidPeriodFailsWithoutTouchingPort() {
		assertThatThrownBy(() -> useCase.getBreakdown(new CategoryBreakdownQuery(
				new PeriodQuery(null, null, LocalDate.of(2026, 1, 1)), Optional.empty())))
				.isInstanceOf(InvalidPeriodException.class);
		verifyNoInteractions(stats);
	}
}
