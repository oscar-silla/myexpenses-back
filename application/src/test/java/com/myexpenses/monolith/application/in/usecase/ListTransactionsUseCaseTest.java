package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.application.in.model.ListTransactionsQuery;
import com.myexpenses.monolith.application.in.model.TransactionPage;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import com.myexpenses.monolith.domain.transaction.TransactionType;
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
class ListTransactionsUseCaseTest {

	@Mock
	CategoryPersistencePort categoryPort;
	@Mock
	TransactionPersistencePort transactionPort;

	ListTransactionsUseCase useCase;
	final PageQuery pageQuery = new PageQuery(1, 20);

	@BeforeEach
	void setUp() {
		lenient().when(categoryPort.findAll()).thenReturn(seed());
		useCase = new ListTransactionsUseCase(new CategoryCatalogService(categoryPort), transactionPort,
				DateRangeFactory.withDefaults(CLOCK));
	}

	private Transaction tx(TransactionType type, String code) {
		return new TransactionFactory(CLOCK).create(type, eur("10.00"),
				catalog().getRequired(new com.myexpenses.monolith.domain.category.CategoryKey(code(code), type)),
				new Description("d"), LocalDate.of(2026, 11, 10));
	}

	@Test
	void byYearMonthPassesResolvedRangeTypeAndPageAndEnriches() {
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 11));
		Transaction t1 = tx(TransactionType.EXPENSE, "HOUSING");
		Transaction t2 = tx(TransactionType.EXPENSE, "LEISURE");
		when(transactionPort.findByPeriodAndType(range, TransactionType.EXPENSE, pageQuery))
				.thenReturn(new PageResult<>(List.of(t1, t2), 1, 20, 22));

		TransactionPage result = useCase.list(new ListTransactionsQuery(
				PeriodQuery.ofMonth(YearMonth.of(2026, 11)), Optional.of(TransactionType.EXPENSE), pageQuery));

		verify(transactionPort).findByPeriodAndType(range, TransactionType.EXPENSE, pageQuery);
		verify(transactionPort, never()).findByPeriod(any(), any());
		verifyNoMoreInteractions(transactionPort);
		assertThat(result.range()).isEqualTo(range);
		assertThat(result.page().totalElements()).isEqualTo(22);
		assertThat(result.page().page()).isEqualTo(1);
		assertThat(result.page().items()).extracting(v -> v.category().key().code().value())
				.containsExactly("HOUSING", "LEISURE");
		assertThat(result.page().items()).extracting(v -> v.transaction()).containsExactly(t1, t2);
	}

	@Test
	void byRange() {
		DateRange range = new DateRange(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 15));
		when(transactionPort.findByPeriod(range, pageQuery))
				.thenReturn(new PageResult<>(List.of(), 1, 20, 0));

		TransactionPage result = useCase.list(new ListTransactionsQuery(
				PeriodQuery.ofRange(range.from(), range.to()), Optional.empty(), pageQuery));

		assertThat(result.range()).isEqualTo(range);
		assertThat(result.page().items()).isEmpty();
		verify(transactionPort, never()).findByPeriodAndType(any(), any(), any());
	}

	@Test
	void emptyPeriodUsesCurrentMonthOfClock() {
		DateRange range = DateRange.ofMonth(YearMonth.of(2026, 12));
		when(transactionPort.findByPeriod(range, pageQuery))
				.thenReturn(new PageResult<>(List.of(), 1, 20, 0));

		TransactionPage result = useCase
				.list(new ListTransactionsQuery(PeriodQuery.empty(), Optional.empty(), pageQuery));

		assertThat(result.range()).isEqualTo(range);
		verify(transactionPort).findByPeriod(range, pageQuery);
		verify(transactionPort, never()).findByPeriodAndType(any(), any(), any());
		verifyNoMoreInteractions(transactionPort);
	}

	@Test
	void invalidPeriodsFailWithoutTouchingPort() {
		List<PeriodQuery> invalid = List.of(
				new PeriodQuery(YearMonth.of(2026, 11), LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 5)),
				new PeriodQuery(null, LocalDate.of(2026, 11, 1), null),
				PeriodQuery.ofRange(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 31)));
		for (PeriodQuery p : invalid) {
			assertThatThrownBy(() -> useCase.list(new ListTransactionsQuery(p, Optional.empty(), pageQuery)))
					.isInstanceOf(InvalidPeriodException.class);
		}
		verifyNoInteractions(transactionPort);
	}
}
