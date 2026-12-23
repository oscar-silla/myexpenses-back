package com.myexpenses.monolith.infrastructure.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.application.in.model.CreateTransactionCommand;
import com.myexpenses.monolith.application.in.model.ListTransactionsQuery;
import com.myexpenses.monolith.application.in.model.TransactionPage;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.port.CreateTransactionInputPort;
import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.exception.CategoryTypeMismatchException;
import com.myexpenses.monolith.domain.exception.InvalidPeriodException;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.application.in.model.UpdateTransactionCommand;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.error.ErrorStatusResolver;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(TransactionController.class)
@Import({TransactionRestMapper.class, PeriodQueryMapper.class, CategoryRestMapper.class,
		TransactionTypeMapper.class, ErrorStatusResolver.class})
class TransactionControllerTest {

	private static final String URL = "/api/v1/transactions";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CreateTransactionInputPort createTransaction;

	@MockitoBean
	private ListTransactionsInputPort listTransactions;

	@MockitoBean
	private com.myexpenses.monolith.application.in.port.GetTransactionInputPort getTransaction;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.UpdateTransactionInputPort updateTransaction;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.DeleteTransactionInputPort deleteTransaction;

	@BeforeEach
	void setUp() {
		when(createTransaction.create(any())).thenReturn(Fixtures.expenseView());
	}

	private ResultActions postJson(String body) throws Exception {
		return mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	/** Construye el JSON omitiendo los campos null. type/amount se insertan tal cual (permite valores invalidos). */
	private static String body(String type, String amount, String category, String description, String date) {
		StringBuilder sb = new StringBuilder("{");
		if (type != null) {
			sb.append("\"type\":").append(type.equals("null") ? type : "\"" + type + "\"").append(',');
		}
		if (amount != null) {
			sb.append("\"amount\":").append(amount).append(',');
		}
		if (category != null) {
			sb.append("\"categoryCode\":\"").append(category).append("\",");
		}
		if (description != null) {
			sb.append("\"description\":\"").append(description).append("\",");
		}
		if (date != null) {
			sb.append("\"date\":\"").append(date).append("\",");
		}
		if (sb.charAt(sb.length() - 1) == ',') {
			sb.setLength(sb.length() - 1);
		}
		return sb.append('}').toString();
	}

	// ---------- POST ----------

	@Test
	void createReturns201WithLocationAndNegativeSignedAmountForExpense() throws Exception {
		postJson(body("EXPENSE", "142.30", "GROCERIES", "Compra Mercadona", "2026-12-11"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "/api/v1/transactions/" + Fixtures.TX_ID))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.id").value(Fixtures.TX_ID.toString()))
				.andExpect(jsonPath("$.type").value("EXPENSE"))
				.andExpect(jsonPath("$.amount").value(142.30))
				.andExpect(jsonPath("$.signedAmount").value(-142.30))
				.andExpect(jsonPath("$.currency").value("EUR"))
				.andExpect(jsonPath("$.description").value("Compra Mercadona"))
				.andExpect(jsonPath("$.date").value("2026-12-11"))
				.andExpect(jsonPath("$.category.code").value("GROCERIES"))
				.andExpect(jsonPath("$.category.name").value("Supermercado"))
				.andExpect(jsonPath("$.category.color").value("#22C55E"))
				.andExpect(jsonPath("$.createdAt").exists());
	}

	@Test
	void createIncomeHasPositiveSignedAmount() throws Exception {
		when(createTransaction.create(any())).thenReturn(Fixtures.incomeView());
		postJson(body("INCOME", "620.00", "FREELANCE", "Proyecto web", null))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.signedAmount").value(620.00));
	}

	@Test
	void createWithoutDatePassesNullDateToInputPort() throws Exception {
		postJson(body("INCOME", "620.00", "FREELANCE", "Proyecto web", null)).andExpect(status().isCreated());

		CreateTransactionCommand command = captureCommand();
		assertThat(command.date()).isNull();
		assertThat(command.type()).isEqualTo(TransactionType.INCOME);
		assertThat(command.amount().amount()).isEqualByComparingTo("620.00");
		assertThat(command.categoryCode().value()).isEqualTo("FREELANCE");
		assertThat(command.description().value()).isEqualTo("Proyecto web");
	}

	@Test
	void createWithDatePassesItAsIs() throws Exception {
		postJson(body("EXPENSE", "142.30", "GROCERIES", "Compra", "2026-12-11")).andExpect(status().isCreated());
		assertThat(captureCommand().date()).isEqualTo(LocalDate.of(2026, 12, 11));
	}

	@Test
	void createAcceptsBoundaryAmountsAndLengths() throws Exception {
		postJson(body("EXPENSE", "0.01", "A".repeat(32), "d".repeat(60), null)).andExpect(status().isCreated());
		postJson(body("EXPENSE", "999999999.99", "GROCERIES", "x", null)).andExpect(status().isCreated());
	}

	private CreateTransactionCommand captureCommand() {
		ArgumentCaptor<CreateTransactionCommand> captor = ArgumentCaptor.forClass(CreateTransactionCommand.class);
		verify(createTransaction).create(captor.capture());
		return captor.getValue();
	}

	@Test
	void createWithEmptyObjectReportsAllRequiredFields() throws Exception {
		postJson("{}")
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.instance").value(URL))
				.andExpect(jsonPath("$.errors[*].field")
						.value(containsInAnyOrder("type", "amount", "categoryCode", "description")));
		verifyNoInteractions(createTransaction);
	}

	static Stream<String[]> invalidBodies() {
		return Stream.of(
				new String[] {"amount 0", "amount", body("EXPENSE", "0", "GROCERIES", "d", null)},
				new String[] {"amount 0.001", "amount", body("EXPENSE", "0.001", "GROCERIES", "d", null)},
				new String[] {"amount negative", "amount", body("EXPENSE", "-5", "GROCERIES", "d", null)},
				new String[] {"amount too big", "amount", body("EXPENSE", "1000000000.00", "GROCERIES", "d", null)},
				new String[] {"amount just over max", "amount", body("EXPENSE", "999999999.999", "GROCERIES", "d", null)},
				new String[] {"description empty", "description", body("EXPENSE", "1", "GROCERIES", "", null)},
				new String[] {"description 61", "description", body("EXPENSE", "1", "GROCERIES", "d".repeat(61), null)},
				new String[] {"category empty", "categoryCode", body("EXPENSE", "1", "", "d", null)},
				new String[] {"category 33", "categoryCode", body("EXPENSE", "1", "C".repeat(33), "d", null)},
				new String[] {"type null", "type", body("null", "1", "GROCERIES", "d", null)});
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("invalidBodies")
	void createWithInvalidFieldReturns400WithFieldError(String name, String field, String json) throws Exception {
		postJson(json)
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field").value(hasItem(field)));
		verifyNoInteractions(createTransaction);
	}

	@Test
	void createWithBlankDescriptionIsRejectedAsBadRequest() throws Exception {
		// "   " pasa @Size(min=1) del contrato; lo rechaza Description en el dominio.
		postJson(body("EXPENSE", "1", "GROCERIES", "   ", null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value(anyOf(is("INVALID_DESCRIPTION"), is("VALIDATION_ERROR"))));
		verify(createTransaction, never()).create(any());
	}

	@Test
	void createWithBlankCategoryCodeIsRejected() throws Exception {
		postJson(body("EXPENSE", "1", "   ", "d", null))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field").value(hasItem("categoryCode")));
		verify(createTransaction, never()).create(any());
	}

	@Test
	void createWithInvalidTypeReturns400() throws Exception {
		postJson(body("TRANSFER", "1", "GROCERIES", "d", null))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(createTransaction);
	}

	@Test
	void createWithMalformedJsonReturns400() throws Exception {
		postJson("{not json")
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[0].field").value("body"));
	}

	@Test
	void createWithInvalidDateReturns400() throws Exception {
		postJson(body("EXPENSE", "1", "GROCERIES", "d", "2026-13-45"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void createWithoutBodyReturns400() throws Exception {
		mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	@Test
	void createWithTooManyDecimalsReturnsInvalidAmountFromDomain() throws Exception {
		postJson(body("EXPENSE", "0.011", "GROCERIES", "d", null))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("INVALID_AMOUNT"));
		verifyNoInteractions(createTransaction);
	}

	@Test
	void createWithUnknownCategoryReturns404CategoryNotFound() throws Exception {
		when(createTransaction.create(any()))
				.thenThrow(new CategoryNotFoundException("No EXPENSE category with code SALARY"));
		postJson(body("EXPENSE", "10", "SALARY", "d", null))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"))
				.andExpect(jsonPath("$.detail").value("No EXPENSE category with code SALARY"))
				.andExpect(jsonPath("$.instance").value(URL));
	}

	@Test
	void createWithCategoryTypeMismatchReturns400CategoryTypeMismatch() throws Exception {
		when(createTransaction.create(any()))
				.thenThrow(new CategoryTypeMismatchException("GROCERIES is not an INCOME category"));
		postJson(body("INCOME", "10", "GROCERIES", "d", null))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("CATEGORY_TYPE_MISMATCH"))
				.andExpect(jsonPath("$.detail").value("GROCERIES is not an INCOME category"))
				.andExpect(jsonPath("$.instance").value(URL));
	}

	@Test
	void createWithUnexpectedFailureReturns500WithoutLeakingMessage() throws Exception {
		when(createTransaction.create(any())).thenThrow(new IllegalStateException("jdbc:postgresql://secret-host"));
		postJson(body("EXPENSE", "10", "GROCERIES", "d", null))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(content().string(not(containsString("secret-host"))));
	}

	// ---------- GET list ----------

	private TransactionPage page(List<TransactionView> items, int page, int size, long total) {
		return new TransactionPage(DateRange.ofMonth(YearMonth.of(2026, 12)),
				new PageResult<>(items, page, size, total));
	}

	private ListTransactionsQuery captureQuery() {
		ArgumentCaptor<ListTransactionsQuery> captor = ArgumentCaptor.forClass(ListTransactionsQuery.class);
		verify(listTransactions).list(captor.capture());
		return captor.getValue();
	}

	@Test
	void listWithoutParamsUsesDefaultsAndEmptyPeriod() throws Exception {
		when(listTransactions.list(any())).thenReturn(page(List.of(), 0, 20, 0));
		mockMvc.perform(get(URL)).andExpect(status().isOk());

		ListTransactionsQuery q = captureQuery();
		assertThat(q.pageQuery().page()).isZero();
		assertThat(q.pageQuery().size()).isEqualTo(20);
		assertThat(q.type()).isNull();
		assertThat(q.period().yearMonth()).isNull();
		assertThat(q.period().from()).isNull();
		assertThat(q.period().to()).isNull();
	}

	@Test
	void listMapsYearMonthTypePageAndSize() throws Exception {
		when(listTransactions.list(any())).thenReturn(page(List.of(), 2, 50, 0));
		mockMvc.perform(get(URL).param("yearMonth", "2026-12").param("type", "EXPENSE")
				.param("page", "2").param("size", "50")).andExpect(status().isOk());

		ListTransactionsQuery q = captureQuery();
		assertThat(q.period().yearMonth()).isEqualTo(YearMonth.of(2026, 12));
		assertThat(q.type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(q.pageQuery().page()).isEqualTo(2);
		assertThat(q.pageQuery().size()).isEqualTo(50);
	}

	@Test
	void listMapsFromAndTo() throws Exception {
		when(listTransactions.list(any())).thenReturn(page(List.of(), 0, 20, 0));
		mockMvc.perform(get(URL).param("from", "2026-12-01").param("to", "2026-12-15")).andExpect(status().isOk());

		ListTransactionsQuery q = captureQuery();
		assertThat(q.period().from()).isEqualTo(LocalDate.of(2026, 12, 1));
		assertThat(q.period().to()).isEqualTo(LocalDate.of(2026, 12, 15));
		assertThat(q.period().yearMonth()).isNull();
	}

	@Test
	void listReturnsPeriodItemsAndPagination() throws Exception {
		when(listTransactions.list(any())).thenReturn(
				page(List.of(Fixtures.expenseView(), Fixtures.incomeView()), 0, 2, 5));
		mockMvc.perform(get(URL).param("yearMonth", "2026-12"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.period.from").value("2026-12-01"))
				.andExpect(jsonPath("$.period.to").value("2026-12-31"))
				.andExpect(jsonPath("$.items", hasSize(2)))
				.andExpect(jsonPath("$.items[0].type").value("EXPENSE"))
				.andExpect(jsonPath("$.items[0].signedAmount").value(-142.30))
				.andExpect(jsonPath("$.items[0].category.code").value("GROCERIES"))
				.andExpect(jsonPath("$.items[1].type").value("INCOME"))
				.andExpect(jsonPath("$.items[1].signedAmount").value(620.00))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3));
	}

	@ParameterizedTest
	@ValueSource(strings = {"yearMonth=2026-13", "yearMonth=abc", "yearMonth=2026-1", "from=notadate&to=2026-12-01",
			"type=FOO", "page=-1", "size=0", "size=101", "page=abc", "size=abc"})
	void listWithInvalidParamReturns400(String query) throws Exception {
		mockMvc.perform(get(URL + "?" + query))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(listTransactions);
	}

	@Test
	void invalidYearMonthReportsFieldError() throws Exception {
		mockMvc.perform(get(URL).param("yearMonth", "2026-13"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field").value(hasItem("yearMonth")));
	}

	@Test
	void listPassesInvalidPeriodFromDomainAs400() throws Exception {
		when(listTransactions.list(any()))
				.thenThrow(new InvalidPeriodException("yearMonth and from/to are mutually exclusive"));
		mockMvc.perform(get(URL).param("yearMonth", "2026-12").param("from", "2026-12-01").param("to", "2026-12-02"))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("INVALID_PERIOD"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("yearMonth and from/to are mutually exclusive"));

		org.mockito.Mockito.doThrow(new InvalidPeriodException("from requires to")).when(listTransactions).list(any());
		mockMvc.perform(get(URL).param("from", "2026-12-01"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
	}

	@Test
	void listWithUnexpectedFailureReturns500() throws Exception {
		when(listTransactions.list(any())).thenThrow(new RuntimeException("boom internal"));
		mockMvc.perform(get(URL))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
				.andExpect(content().string(not(containsString("boom internal"))));
	}

	private static final String ITEM = URL + "/" + Fixtures.TX_ID;
	private static final TransactionId ID = new TransactionId(Fixtures.TX_ID);
	private static final String VALID_UPDATE =
			body("EXPENSE", "142.30", "GROCERIES", "Compra Mercadona", "2026-12-11");

	private ResultActions putJson(String url, String json) throws Exception {
		return mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private void expectNotFound(ResultActions result) throws Exception {
		result.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("TRANSACTION_NOT_FOUND"))
				.andExpect(jsonPath("$.instance").value(ITEM));
	}

	@Test
	void getByIdReturns200WithTransaction() throws Exception {
		when(getTransaction.get(ID)).thenReturn(Fixtures.expenseView());
		mockMvc.perform(get(ITEM))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(Fixtures.TX_ID.toString()))
				.andExpect(jsonPath("$.type").value("EXPENSE"))
				.andExpect(jsonPath("$.amount").value(142.30))
				.andExpect(jsonPath("$.signedAmount").value(-142.30))
				.andExpect(jsonPath("$.description").value("Compra Mercadona"))
				.andExpect(jsonPath("$.date").value("2026-12-11"))
				.andExpect(jsonPath("$.category.code").value("GROCERIES"))
				.andExpect(jsonPath("$.createdAt").exists());
	}

	@Test
	void getUnknownIdReturns404TransactionNotFound() throws Exception {
		when(getTransaction.get(ID)).thenThrow(new TransactionNotFoundException("Transaction not found"));
		expectNotFound(mockMvc.perform(get(ITEM)));
	}

	@Test
	void updateReturns200AndPassesCommandToInputPort() throws Exception {
		when(updateTransaction.update(any())).thenReturn(Fixtures.expenseView());
		putJson(ITEM, VALID_UPDATE)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(Fixtures.TX_ID.toString()))
				.andExpect(jsonPath("$.signedAmount").value(-142.30));

		ArgumentCaptor<UpdateTransactionCommand> captor = ArgumentCaptor.forClass(UpdateTransactionCommand.class);
		verify(updateTransaction).update(captor.capture());
		UpdateTransactionCommand command = captor.getValue();
		assertThat(command.id()).isEqualTo(ID);
		assertThat(command.type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(command.amount().amount()).isEqualByComparingTo("142.30");
		assertThat(command.categoryCode().value()).isEqualTo("GROCERIES");
		assertThat(command.description().value()).isEqualTo("Compra Mercadona");
		assertThat(command.date()).isEqualTo(LocalDate.of(2026, 12, 11));
	}

	@Test
	void updateUnknownIdReturns404TransactionNotFound() throws Exception {
		when(updateTransaction.update(any())).thenThrow(new TransactionNotFoundException("Transaction not found"));
		expectNotFound(putJson(ITEM, VALID_UPDATE));
	}

	@Test
	void updateWithUnknownCategoryReturns404CategoryNotFound() throws Exception {
		when(updateTransaction.update(any())).thenThrow(new CategoryNotFoundException("No category"));
		putJson(ITEM, VALID_UPDATE)
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"));
	}

	@Test
	void updateWithEmptyObjectReportsAllFiveRequiredFields() throws Exception {
		putJson(ITEM, "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field")
						.value(containsInAnyOrder("type", "amount", "categoryCode", "description", "date")));
		verifyNoInteractions(updateTransaction);
	}

	static Stream<String[]> invalidUpdateBodies() {
		return Stream.concat(invalidBodies().map(c -> new String[] {c[0], c[1],
				c[2].substring(0, c[2].length() - 1) + ",\"date\":\"2026-12-11\"}"}), Stream.of(
				new String[] {"type missing", "type", body(null, "1", "GROCERIES", "d", "2026-12-11")},
				new String[] {"amount missing", "amount", body("EXPENSE", null, "GROCERIES", "d", "2026-12-11")},
				new String[] {"category missing", "categoryCode", body("EXPENSE", "1", null, "d", "2026-12-11")},
				new String[] {"description missing", "description", body("EXPENSE", "1", "GROCERIES", null, "2026-12-11")},
				new String[] {"date missing", "date", body("EXPENSE", "1", "GROCERIES", "d", null)},
				new String[] {"category blank", "categoryCode", body("EXPENSE", "1", "   ", "d", "2026-12-11")}));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("invalidUpdateBodies")
	void updateWithInvalidFieldReturns400WithFieldError(String name, String field, String json) throws Exception {
		putJson(ITEM, json)
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.errors[*].field").value(hasItem(field)));
		verifyNoInteractions(updateTransaction);
	}

	@ParameterizedTest
	@ValueSource(strings = {"TRANSFER", "expense"})
	void updateWithInvalidTypeReturns400(String type) throws Exception {
		putJson(ITEM, body(type, "1", "GROCERIES", "d", "2026-12-11"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(updateTransaction);
	}

	@Test
	void updateWithInvalidDateOrMissingBodyReturns400() throws Exception {
		putJson(ITEM, body("EXPENSE", "1", "GROCERIES", "d", "2026-13-45"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		mockMvc.perform(put(ITEM).contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(updateTransaction);
	}

	@Test
	void updateWithTooManyDecimalsReturnsInvalidAmount() throws Exception {
		putJson(ITEM, body("EXPENSE", "0.011", "GROCERIES", "d", "2026-12-11"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_AMOUNT"));
		verifyNoInteractions(updateTransaction);
	}

	@Test
	void updateWithBlankDescriptionReturnsInvalidDescription() throws Exception {
		putJson(ITEM, body("EXPENSE", "1", "GROCERIES", "   ", "2026-12-11"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_DESCRIPTION"));
		verifyNoInteractions(updateTransaction);
	}

	@Test
	void deleteReturns204WithoutBody() throws Exception {
		mockMvc.perform(delete(ITEM)).andExpect(status().isNoContent()).andExpect(content().string(""));
		verify(deleteTransaction).delete(ID);
	}

	@Test
	void deleteUnknownIdReturns404TransactionNotFound() throws Exception {
		doThrow(new TransactionNotFoundException("Transaction not found")).when(deleteTransaction).delete(ID);
		expectNotFound(mockMvc.perform(delete(ITEM)));
	}

	@Test
	void nonUuidIdReturns400WithIdFieldErrorOnTheThreeOperations() throws Exception {
		for (ResultActions result : List.of(mockMvc.perform(get(URL + "/abc")),
				putJson(URL + "/abc", VALID_UPDATE), mockMvc.perform(delete(URL + "/abc")))) {
			result.andExpect(status().isBadRequest())
					.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
					.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
					.andExpect(jsonPath("$.errors[*].field").value(hasItem("id")));
		}
		verifyNoInteractions(getTransaction, updateTransaction, deleteTransaction);
	}
}
