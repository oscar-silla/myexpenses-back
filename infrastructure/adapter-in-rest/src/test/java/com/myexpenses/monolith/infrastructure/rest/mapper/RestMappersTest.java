package com.myexpenses.monolith.infrastructure.rest.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.application.in.model.CategoryBreakdownResult;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.statistics.CategoryBreakdown;
import com.myexpenses.monolith.domain.statistics.CategoryShare;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.dto.CreateTransactionRequest;
import com.myexpenses.monolith.infrastructure.rest.error.InvalidRequestException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class RestMappersTest {

	private static final com.myexpenses.monolith.infrastructure.rest.dto.TransactionType DTO_INCOME =
			com.myexpenses.monolith.infrastructure.rest.dto.TransactionType.INCOME;

	private final TransactionTypeMapper typeMapper = new TransactionTypeMapper();
	private final PeriodQueryMapper periodMapper = new PeriodQueryMapper();
	private final CategoryRestMapper categoryMapper = new CategoryRestMapper(typeMapper);
	private final TransactionRestMapper txMapper = new TransactionRestMapper(typeMapper, periodMapper, categoryMapper);
	private final StatisticsRestMapper statsMapper = new StatisticsRestMapper(typeMapper, periodMapper);

	@Test
	void typeMapperRoundTripsAndHandlesNull() {
		assertThat(typeMapper.toDomain(com.myexpenses.monolith.infrastructure.rest.dto.TransactionType.EXPENSE))
				.isEqualTo(TransactionType.EXPENSE);
		assertThat(typeMapper.toDto(TransactionType.INCOME)).isEqualTo(DTO_INCOME);
		assertThat(typeMapper.toDomain(null)).isNull();
	}

	@Test
	void typeMapperToDomainReturnsNullForNull() {
		assertThat(typeMapper.toDomain(null)).isNull();
	}

	@Test
	void periodMapperParsesYearMonthAndRejectsMalformed() {
		assertThat(periodMapper.toDomain("2026-12", null, null).yearMonth()).isEqualTo(YearMonth.of(2026, 12));
		assertThat(periodMapper.toDomain(null, null, null)).isEqualTo(PeriodQuery.empty());
		assertThatThrownBy(() -> periodMapper.toDomain("2026-13", null, null))
				.isInstanceOfSatisfying(InvalidRequestException.class,
						e -> assertThat(e.getField()).isEqualTo("yearMonth"));
	}

	@Test
	void transactionResponseCreatedAtIsUtcAndSignedAmountNegativeForExpense() {
		var response = txMapper.toResponse(Fixtures.expenseView());
		assertThat(response.getCreatedAt().getOffset()).isEqualTo(ZoneOffset.UTC);
		assertThat(response.getCreatedAt().toInstant()).isEqualTo(Instant.parse("2026-12-11T10:15:30Z"));
		assertThat(response.getSignedAmount()).isEqualByComparingTo("-142.30");
		assertThat(response.getAmount()).isEqualByComparingTo("142.30");
		assertThat(response.getCurrency()).isEqualTo("EUR");
		assertThat(response.getDate()).isEqualTo(LocalDate.of(2026, 12, 11));
	}

	@Test
	void toCommandKeepsNullDate() {
		var request = new CreateTransactionRequest(DTO_INCOME, new BigDecimal("1.50"), "FREELANCE", "x");
		assertThat(txMapper.toCommand(request).date()).isNull();
	}

	@Test
	void toCommandWithBlankCategoryThrowsInvalidRequest() {
		var request = new CreateTransactionRequest(DTO_INCOME, new BigDecimal("1.50"), "  ", "x");
		assertThatThrownBy(() -> txMapper.toCommand(request)).isInstanceOf(InvalidRequestException.class);
	}

	@Test
	void breakdownPercentageHasScaleOne() {
		CategoryBreakdown breakdown = new CategoryBreakdown(TransactionType.EXPENSE, Money.eur(new BigDecimal("10")),
				List.of(new CategoryShare(Fixtures.groceries(), Money.eur(new BigDecimal("10")), new BigDecimal("100"))));
		var response = statsMapper.toResponse(
				new CategoryBreakdownResult(DateRange.ofMonth(YearMonth.of(2026, 12)), List.of(breakdown)));
		BigDecimal pct = response.getGroups().getFirst().getCategories().getFirst().getPercentage();
		assertThat(pct.scale()).isEqualTo(1);
		assertThat(pct).isEqualByComparingTo("100.0");
	}

	@Test
	void breakdownQueryMapsOptionalType() {
		assertThat(statsMapper.toBreakdownQuery(null, null, null, null).type()).isNull();
		assertThat(statsMapper.toBreakdownQuery(null, null, null, DTO_INCOME).type())
				.isEqualTo(TransactionType.INCOME);
	}

	@Test
	void updateRequestMapsToCommandWithAllFields() {
		java.util.UUID id = java.util.UUID.randomUUID();
		var request = new com.myexpenses.monolith.infrastructure.rest.dto.UpdateTransactionRequest(
				DTO_INCOME, new BigDecimal("1.5"), "FREELANCE", "x", LocalDate.of(2026, 11, 30));
		var command = txMapper.toCommand(id, request);
		assertThat(command.id().value()).isEqualTo(id);
		assertThat(command.type()).isEqualTo(TransactionType.INCOME);
		assertThat(command.amount()).isEqualTo(Money.eur(new BigDecimal("1.50")));
		assertThat(command.categoryCode().value()).isEqualTo("FREELANCE");
		assertThat(command.description().value()).isEqualTo("x");
		assertThat(command.date()).isEqualTo(LocalDate.of(2026, 11, 30));
	}

	@Test
	void updateRequestWithBlankCategoryThrowsInvalidRequest() {
		var request = new com.myexpenses.monolith.infrastructure.rest.dto.UpdateTransactionRequest(
				DTO_INCOME, BigDecimal.ONE, "  ", "x", LocalDate.of(2026, 12, 1));
		assertThatThrownBy(() -> txMapper.toCommand(java.util.UUID.randomUUID(), request))
				.isInstanceOf(InvalidRequestException.class);
	}
}
