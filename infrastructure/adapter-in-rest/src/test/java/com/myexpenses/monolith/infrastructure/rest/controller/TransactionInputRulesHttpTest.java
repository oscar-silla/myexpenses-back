package com.myexpenses.monolith.infrastructure.rest.controller;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.in.usecase.CreateTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.DeleteTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.GetTransactionUseCase;
import com.myexpenses.monolith.application.in.usecase.UpdateTransactionUseCase;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.category.RandomUuidCategoryCodeGenerator;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.error.ErrorStatusResolver;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Reglas de entrada de alta y edicion (formato de categoryCode y rango de fecha) a traves de HTTP con los casos
 * de uso y el dominio reales; solo se simulan los puertos de persistencia.
 */
@WebMvcTest(TransactionController.class)
@Import({TransactionRestMapper.class, PeriodQueryMapper.class, CategoryRestMapper.class,
		TransactionTypeMapper.class, ErrorStatusResolver.class, TransactionInputRulesHttpTest.UseCases.class})
class TransactionInputRulesHttpTest {

	private static final String URL = "/api/v1/transactions";
	private static final TransactionId ID = new TransactionId(UUID.fromString("11111111-1111-1111-1111-111111111111"));
	private static final String ITEM = URL + "/11111111-1111-1111-1111-111111111111";
	private static final String GENERATED_CODE = new RandomUuidCategoryCodeGenerator().generate().value();
	private static final List<String> SEED_EXPENSE_CODES =
			List.of("HOUSING", "GROCERIES", "LEISURE", "TRANSPORT", "UTILITIES");
	private static final List<String> SEED_INCOME_CODES = List.of("SALARY", "FREELANCE", "INVESTMENTS");

	@TestConfiguration
	static class UseCases {

		@Bean
		CategoryCatalogService categoryCatalogService(CategoryPersistencePort categories) {
			return new CategoryCatalogService(categories);
		}

		@Bean
		CreateTransactionUseCase createTransaction(CategoryCatalogService catalog, TransactionPersistencePort port) {
			return new CreateTransactionUseCase(catalog, port, new TransactionFactory(
					Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC)));
		}

		@Bean
		UpdateTransactionUseCase updateTransaction(CategoryCatalogService catalog, TransactionPersistencePort port) {
			return new UpdateTransactionUseCase(catalog, port);
		}

		@Bean
		GetTransactionUseCase getTransaction(CategoryCatalogService catalog, TransactionPersistencePort port) {
			return new GetTransactionUseCase(catalog, port);
		}

		@Bean
		DeleteTransactionUseCase deleteTransaction(TransactionPersistencePort port) {
			return new DeleteTransactionUseCase(port);
		}
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TransactionPersistencePort transactions;

	@MockitoBean
	private CategoryPersistencePort categories;

	@MockitoBean
	private ListTransactionsInputPort listTransactions;

	@BeforeEach
	void setUp() {
		List<Category> catalog = new ArrayList<>();
		SEED_EXPENSE_CODES.forEach(code -> catalog.add(category(code, TransactionType.EXPENSE)));
		SEED_INCOME_CODES.forEach(code -> catalog.add(category(code, TransactionType.INCOME)));
		catalog.add(category(GENERATED_CODE, TransactionType.EXPENSE));
		when(categories.findAll()).thenReturn(catalog);
		when(transactions.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(transactions.findById(ID)).thenReturn(Optional.of(stored(LocalDate.of(2026, 12, 1))));
		when(transactions.update(any())).thenReturn(true);
	}

	private static Category category(String code, TransactionType type) {
		return new Category(new CategoryKey(new CategoryCode(code), type), code, new HexColor("#112233"), 1);
	}

	private static Transaction stored(LocalDate date) {
		return TransactionFactory.restore(ID, TransactionType.EXPENSE, Money.eur(new BigDecimal("10.00")),
				new CategoryCode("GROCERIES"), new Description("antiguo"), date,
				Instant.parse("2001-01-01T00:00:00Z"));
	}

	/** categoryCode y date se insertan tal cual dentro de la cadena JSON (admite secuencias de escape). */
	private static String body(String type, String categoryCode, String date) {
		return "{\"type\":\"%s\",\"amount\":10.00,\"categoryCode\":\"%s\",\"description\":\"d\",\"date\":\"%s\"}"
				.formatted(type, categoryCode, date);
	}

	private ResultActions create(String json) throws Exception {
		return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private ResultActions update(String json) throws Exception {
		return mockMvc.perform(put(ITEM).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private void verifyNothingWritten() {
		verify(transactions, never()).save(any());
		verify(transactions, never()).update(any());
	}

	private static void expectProblem(ResultActions result, int httpStatus, String code) throws Exception {
		result.andExpect(status().is(httpStatus))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(httpStatus))
				.andExpect(jsonPath("$.code").value(code));
	}

	// ---------- categoryCode ----------

	@ParameterizedTest(name = "[{index}] {0}")
	@ValueSource(strings = {"GRO\\r\\nCERIES", "GROCERIES\\n", "GROCERIES\\r", "\\nGROCERIES", "GROCERIES\\r\\n",
			"GRO\\tCERIES", "GRO CERIES", "GROCERIES ", "GRO.CERIES", "../GROCERIES", "GRO/CERIES", "GRO%0ACERIES",
			"GRO;CERIES", "<script>", "ALIMENTACI\u00d3N", "GRO\\u0000CERIES", "GRO\\u2028CERIES"})
	void categoryCodeWithForbiddenCharactersIs400OnCreateAndUpdate(String categoryCode) throws Exception {
		String json = body("EXPENSE", categoryCode, "2026-12-11");
		for (ResultActions result : List.of(create(json), update(json))) {
			expectProblem(result, 400, "VALIDATION_ERROR");
			result.andExpect(jsonPath("$.errors[*].field").value(hasItem("categoryCode")));
		}
		verifyNothingWritten();
	}

	static Stream<String[]> acceptedCodes() {
		return Stream.concat(
				Stream.concat(SEED_EXPENSE_CODES.stream(), Stream.of(GENERATED_CODE))
						.map(code -> new String[] {"EXPENSE", code}),
				SEED_INCOME_CODES.stream().map(code -> new String[] {"INCOME", code}));
	}

	@ParameterizedTest(name = "{0} {1}")
	@MethodSource("acceptedCodes")
	void seedAndGeneratedCategoryCodesAreAcceptedOnCreateAndUpdate(String type, String categoryCode) throws Exception {
		create(body(type, categoryCode, "2026-12-11")).andExpect(status().isCreated())
				.andExpect(jsonPath("$.category.code").value(categoryCode));
		update(body(type, categoryCode, "2026-12-11")).andExpect(status().isOk())
				.andExpect(jsonPath("$.category.code").value(categoryCode));
	}

	@Test
	void generatedCategoryCodeIs32HexCharacters() {
		org.assertj.core.api.Assertions.assertThat(GENERATED_CODE).matches("[0-9a-f]{32}");
	}

	@ParameterizedTest
	@ValueSource(strings = {"my_code", "my-code", "Abc123"})
	void allowedCharactersPassValidationAndReachTheCatalog(String categoryCode) throws Exception {
		String json = body("EXPENSE", categoryCode, "2026-12-11");
		expectProblem(create(json), 404, "CATEGORY_NOT_FOUND");
		expectProblem(update(json), 404, "CATEGORY_NOT_FOUND");
	}

	// ---------- rango de fecha ----------

	@ParameterizedTest
	@ValueSource(strings = {"1900-01-01", "2100-12-31"})
	void inclusiveDateLimitsAreAcceptedOnCreateAndUpdate(String date) throws Exception {
		create(body("EXPENSE", "GROCERIES", date)).andExpect(status().isCreated())
				.andExpect(jsonPath("$.date").value(date));
		update(body("EXPENSE", "GROCERIES", date)).andExpect(status().isOk())
				.andExpect(jsonPath("$.date").value(date));
	}

	@ParameterizedTest
	@ValueSource(strings = {"1899-12-31", "2101-01-01"})
	void datesOutsideTheRangeAre400InvalidDateOnCreateAndUpdate(String date) throws Exception {
		expectProblem(create(body("EXPENSE", "GROCERIES", date)), 400, "INVALID_DATE");
		expectProblem(update(body("EXPENSE", "GROCERIES", date)), 400, "INVALID_DATE");
		verifyNothingWritten();
	}

	@ParameterizedTest
	@ValueSource(strings = {"1899-12-31", "2101-01-01"})
	void updatingAnUnknownIdWithADateOutOfRangeIs404(String date) throws Exception {
		when(transactions.findById(ID)).thenReturn(Optional.empty());

		expectProblem(update(body("EXPENSE", "GROCERIES", date)), 404, "TRANSACTION_NOT_FOUND");
		verifyNothingWritten();
	}

	@ParameterizedTest
	@ValueSource(strings = {"1899-12-31", "2101-01-01"})
	void storedTransactionOutOfRangeCanBeReadDeletedAndCorrected(String date) throws Exception {
		when(transactions.findById(ID)).thenReturn(Optional.of(stored(LocalDate.parse(date))));
		when(transactions.delete(ID)).thenReturn(true);

		mockMvc.perform(get(ITEM)).andExpect(status().isOk()).andExpect(jsonPath("$.date").value(date));
		update(body("EXPENSE", "GROCERIES", "2026-12-11")).andExpect(status().isOk());
		mockMvc.perform(delete(ITEM)).andExpect(status().isNoContent());
		verify(transactions).delete(ID);
	}
}
