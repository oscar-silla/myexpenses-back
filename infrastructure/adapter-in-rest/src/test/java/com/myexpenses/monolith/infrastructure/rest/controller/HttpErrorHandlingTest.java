package com.myexpenses.monolith.infrastructure.rest.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.myexpenses.monolith.application.in.port.CreateTransactionInputPort;
import com.myexpenses.monolith.application.in.port.GetCategoryBreakdownInputPort;
import com.myexpenses.monolith.application.in.port.GetPeriodSummaryInputPort;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.infrastructure.rest.error.ErrorStatusResolver;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.StatisticsRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Errores transversales de HTTP (404, 405, 415) con todos los controllers cargados. */
@WebMvcTest
@Import({TransactionRestMapper.class, PeriodQueryMapper.class, CategoryRestMapper.class, StatisticsRestMapper.class,
		TransactionTypeMapper.class, ErrorStatusResolver.class})
class HttpErrorHandlingTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CreateTransactionInputPort createTransaction;
	@MockitoBean
	private ListTransactionsInputPort listTransactions;
	@MockitoBean
	private ListCategoriesInputPort listCategories;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.CreateCategoryInputPort createCategory;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.UpdateCategoryInputPort updateCategory;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.DeleteCategoryInputPort deleteCategory;
	@MockitoBean
	private GetPeriodSummaryInputPort getPeriodSummary;
	@MockitoBean
	private GetCategoryBreakdownInputPort getCategoryBreakdown;

	@MockitoBean
	private com.myexpenses.monolith.application.in.port.GetTransactionInputPort getTransaction;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.UpdateTransactionInputPort updateTransaction;
	@MockitoBean
	private com.myexpenses.monolith.application.in.port.DeleteTransactionInputPort deleteTransaction;

	@Test
	void summaryLiteralRouteWinsOverTransactionIdTemplate() throws Exception {
		org.mockito.Mockito.when(getPeriodSummary.getSummary(org.mockito.ArgumentMatchers.any()))
				.thenThrow(new com.myexpenses.monolith.domain.exception.InvalidPeriodException("probe"));
		mockMvc.perform(get("/api/v1/transactions/summary"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
		org.mockito.Mockito.verifyNoInteractions(getTransaction);
	}

	@Test
	void byCategoryLiteralRouteWinsOverTransactionIdTemplate() throws Exception {
		org.mockito.Mockito.when(getCategoryBreakdown.getBreakdown(org.mockito.ArgumentMatchers.any()))
				.thenThrow(new com.myexpenses.monolith.domain.exception.InvalidPeriodException("probe"));
		mockMvc.perform(get("/api/v1/transactions/by-category"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("INVALID_PERIOD"));
		org.mockito.Mockito.verifyNoInteractions(getTransaction);
	}

	@Test
	void patchOnTransactionItemReturns405WithGetPutAndDeleteAllowed() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.patch("/api/v1/transactions/0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e29"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")))
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("PUT")))
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("DELETE")))
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void unknownRouteReturns404ProblemWithNotFoundCode() throws Exception {
		mockMvc.perform(get("/api/v1/nope"))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.instance").value("/api/v1/nope"));
	}

	@Test
	void methodNotAllowedReturns405ProblemWithAllowHeader() throws Exception {
		mockMvc.perform(delete("/api/v1/transactions"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().exists(HttpHeaders.ALLOW))
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")))
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("POST")))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void methodNotAllowedOnCategoriesReturnsAllowHeader() throws Exception {
		mockMvc.perform(put("/api/v1/categories"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().exists(HttpHeaders.ALLOW))
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("GET")))
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void putOnCategoryItemReturns405WithPatchAndDeleteAllowed() throws Exception {
		mockMvc.perform(put("/api/v1/categories/EXPENSE/GROCERIES"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("PATCH")))
				.andExpect(header().string(HttpHeaders.ALLOW, containsString("DELETE")))
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void unsupportedMediaTypeReturns415Problem() throws Exception {
		mockMvc.perform(post("/api/v1/transactions").contentType(MediaType.TEXT_PLAIN).content("x"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
	}

	@Test
	void problemSerializesEmptyErrorsArrayWhenNoFieldErrors() throws Exception {
		// Nota del developer: el DTO generado Problem serializa errors: [] cuando no hay errores de campo.
		mockMvc.perform(get("/api/v1/nope"))
				.andExpect(jsonPath("$.errors").isArray())
				.andExpect(jsonPath("$.errors").isEmpty());
	}
}
