package com.myexpenses.monolith.infrastructure.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.myexpenses.monolith.application.in.model.CategoryBreakdownQuery;
import com.myexpenses.monolith.application.in.model.CategoryBreakdownResult;
import com.myexpenses.monolith.application.in.port.GetCategoryBreakdownInputPort;
import com.myexpenses.monolith.application.in.port.GetPeriodSummaryInputPort;
import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.statistics.CategoryBreakdown;
import com.myexpenses.monolith.domain.statistics.CategoryTotal;
import com.myexpenses.monolith.domain.statistics.LargestRemainderPercentageAllocator;
import com.myexpenses.monolith.domain.statistics.PeriodSummary;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.error.ErrorStatusResolver;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.StatisticsRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StatisticsController.class)
@Import({StatisticsRestMapper.class, PeriodQueryMapper.class, TransactionTypeMapper.class, ErrorStatusResolver.class})
class StatisticsControllerTest {

	private static final DateRange DEC = DateRange.ofMonth(YearMonth.of(2026, 12));

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private GetPeriodSummaryInputPort getPeriodSummary;

	@MockitoBean
	private GetCategoryBreakdownInputPort getCategoryBreakdown;

	private static Money eur(String v) {
		return Money.eur(new BigDecimal(v));
	}

	private static CategoryBreakdown incomeBreakdown() {
		return CategoryBreakdown.create(TransactionType.INCOME,
				List.of(new CategoryTotal(Fixtures.salary().key().code(), eur("1000.00")),
						new CategoryTotal(Fixtures.freelance().key().code(), eur("500.00"))),
				Fixtures.catalog(), new LargestRemainderPercentageAllocator());
	}

	private static CategoryBreakdown expenseBreakdown() {
		return CategoryBreakdown.create(TransactionType.EXPENSE,
				List.of(new CategoryTotal(Fixtures.groceries().key().code(), eur("100.00")),
						new CategoryTotal(Fixtures.rent().key().code(), eur("200.00"))),
				Fixtures.catalog(), new LargestRemainderPercentageAllocator());
	}

	@Test
	void summaryReturnsTotalsAndPeriod() throws Exception {
		when(getPeriodSummary.getSummary(any())).thenReturn(PeriodSummary.create(DEC,
				Map.of(TransactionType.INCOME, eur("1500.00"), TransactionType.EXPENSE, eur("300.00"))));

		mockMvc.perform(get("/api/v1/transactions/summary").param("yearMonth", "2026-12"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.period.from").value("2026-12-01"))
				.andExpect(jsonPath("$.period.to").value("2026-12-31"))
				.andExpect(jsonPath("$.currency").value("EUR"))
				.andExpect(jsonPath("$.totalIncome").value(1500.00))
				.andExpect(jsonPath("$.totalExpense").value(300.00))
				.andExpect(jsonPath("$.balance").value(1200.00));

		ArgumentCaptor<PeriodQuery> captor = ArgumentCaptor.forClass(PeriodQuery.class);
		verify(getPeriodSummary).getSummary(captor.capture());
		assertThat(captor.getValue().yearMonth()).isEqualTo(YearMonth.of(2026, 12));
	}

	@Test
	void summaryBalanceIsNegativeWhenExpenseExceedsIncome() throws Exception {
		when(getPeriodSummary.getSummary(any())).thenReturn(
				PeriodSummary.create(DEC, Map.of(TransactionType.EXPENSE, eur("50.00"))));
		mockMvc.perform(get("/api/v1/transactions/summary"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalIncome").value(0.0))
				.andExpect(jsonPath("$.totalExpense").value(50.00))
				.andExpect(jsonPath("$.balance").value(-50.00));
	}

	@Test
	void summaryMapsFromAndTo() throws Exception {
		when(getPeriodSummary.getSummary(any())).thenReturn(PeriodSummary.create(DEC, Map.of()));
		mockMvc.perform(get("/api/v1/transactions/summary").param("from", "2026-12-01").param("to", "2026-12-10"))
				.andExpect(status().isOk());
		ArgumentCaptor<PeriodQuery> captor = ArgumentCaptor.forClass(PeriodQuery.class);
		verify(getPeriodSummary).getSummary(captor.capture());
		assertThat(captor.getValue().from()).hasToString("2026-12-01");
		assertThat(captor.getValue().to()).hasToString("2026-12-10");
	}

	@Test
	void summaryInvalidYearMonthReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/transactions/summary").param("yearMonth", "2026-13"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void summaryInvalidPeriodFromDomainReturns400() throws Exception {
		when(getPeriodSummary.getSummary(any())).thenThrow(new InvalidPeriodException("from requires to"));
		mockMvc.perform(get("/api/v1/transactions/summary").param("from", "2026-12-01"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
	}

	@Test
	void summaryUnexpectedErrorReturns500() throws Exception {
		when(getPeriodSummary.getSummary(any())).thenThrow(new RuntimeException("db down"));
		mockMvc.perform(get("/api/v1/transactions/summary"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));
	}

	@Test
	void byCategoryWithoutTypeReturnsBothGroupsIncomeFirst() throws Exception {
		when(getCategoryBreakdown.getBreakdown(any())).thenReturn(
				new CategoryBreakdownResult(DEC, List.of(incomeBreakdown(), expenseBreakdown())));

		mockMvc.perform(get("/api/v1/transactions/by-category").param("yearMonth", "2026-12"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.period.from").value("2026-12-01"))
				.andExpect(jsonPath("$.currency").value("EUR"))
				.andExpect(jsonPath("$.groups.length()").value(2))
				.andExpect(jsonPath("$.groups[0].type").value("INCOME"))
				.andExpect(jsonPath("$.groups[0].total").value(1500.00))
				.andExpect(jsonPath("$.groups[0].categories[0].code").value("SALARY"))
				.andExpect(jsonPath("$.groups[0].categories[0].name").value("Nomina"))
				.andExpect(jsonPath("$.groups[0].categories[0].color").value("#10B981"))
				.andExpect(jsonPath("$.groups[0].categories[0].amount").value(1000.00))
				.andExpect(jsonPath("$.groups[0].categories[0].percentage").value(66.7))
				.andExpect(jsonPath("$.groups[0].categories[1].percentage").value(33.3))
				.andExpect(jsonPath("$.groups[1].type").value("EXPENSE"))
				.andExpect(jsonPath("$.groups[1].categories[0].code").value("RENT"))
				.andExpect(jsonPath("$.groups[1].categories[0].percentage").value(66.7));

		ArgumentCaptor<CategoryBreakdownQuery> captor = ArgumentCaptor.forClass(CategoryBreakdownQuery.class);
		verify(getCategoryBreakdown).getBreakdown(captor.capture());
		assertThat(captor.getValue().type()).isEmpty();
	}

	@Test
	void byCategoryWithTypeReturnsSingleGroupAndPassesType() throws Exception {
		when(getCategoryBreakdown.getBreakdown(any())).thenReturn(
				new CategoryBreakdownResult(DEC, List.of(expenseBreakdown())));

		mockMvc.perform(get("/api/v1/transactions/by-category").param("type", "EXPENSE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.groups.length()").value(1))
				.andExpect(jsonPath("$.groups[0].type").value("EXPENSE"));

		ArgumentCaptor<CategoryBreakdownQuery> captor = ArgumentCaptor.forClass(CategoryBreakdownQuery.class);
		verify(getCategoryBreakdown).getBreakdown(captor.capture());
		assertThat(captor.getValue().type()).contains(TransactionType.EXPENSE);
	}

	@Test
	void byCategoryInvalidTypeReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/transactions/by-category").param("type", "X"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void byCategoryInvalidPeriodFromDomainReturns400() throws Exception {
		when(getCategoryBreakdown.getBreakdown(any())).thenThrow(new InvalidPeriodException("range too long"));
		mockMvc.perform(get("/api/v1/transactions/by-category").param("from", "2020-01-01").param("to", "2026-01-01"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
	}
}
