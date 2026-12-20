package com.myexpenses.monolith.infrastructure.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.myexpenses.monolith.application.in.model.CreateCategoryCommand;
import com.myexpenses.monolith.application.in.model.DeleteCategoryCommand;
import com.myexpenses.monolith.application.in.model.ListCategoriesQuery;
import com.myexpenses.monolith.application.in.model.UpdateCategoryCommand;
import com.myexpenses.monolith.application.in.port.CreateCategoryInputPort;
import com.myexpenses.monolith.application.in.port.DeleteCategoryInputPort;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.in.port.UpdateCategoryInputPort;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
import com.myexpenses.monolith.domain.exception.CategoryInUseException;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.error.ErrorStatusResolver;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(CategoryController.class)
@Import({CategoryRestMapper.class, PeriodQueryMapper.class, TransactionTypeMapper.class, ErrorStatusResolver.class})
class CategoryControllerTest {

	private static final String URL = "/api/v1/categories";
	private static final String ITEM = URL + "/EXPENSE/GROCERIES";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ListCategoriesInputPort listCategories;
	@MockitoBean
	private CreateCategoryInputPort createCategory;
	@MockitoBean
	private UpdateCategoryInputPort updateCategory;
	@MockitoBean
	private DeleteCategoryInputPort deleteCategory;

	private ResultActions send(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b,
			String body) throws Exception {
		return mockMvc.perform(b.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	// ---------- list ----------

	@Test
	void listReturnsActivityPerCategory() throws Exception {
		when(listCategories.listCategories(any())).thenReturn(List.of(
				new CategoryActivity(Fixtures.salary(), 2, Money.eur(new BigDecimal("1500.00"))),
				new CategoryActivity(Fixtures.groceries(), 0, Money.eur(BigDecimal.ZERO))));
		mockMvc.perform(get(URL))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(2))
				.andExpect(jsonPath("$.items[0].code").value("SALARY"))
				.andExpect(jsonPath("$.items[0].type").value("INCOME"))
				.andExpect(jsonPath("$.items[0].color").value("#10B981"))
				.andExpect(jsonPath("$.items[0].transactionCount").value(2))
				.andExpect(jsonPath("$.items[0].total").value(1500.00))
				.andExpect(jsonPath("$.items[0].currency").value("EUR"))
				.andExpect(jsonPath("$.items[1].transactionCount").value(0));
	}

	@Test
	void listWithoutParamsUsesEmptyPeriodAndNoType() throws Exception {
		when(listCategories.listCategories(any())).thenReturn(List.of());
		mockMvc.perform(get(URL)).andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
		ArgumentCaptor<ListCategoriesQuery> captor = ArgumentCaptor.forClass(ListCategoriesQuery.class);
		verify(listCategories).listCategories(captor.capture());
		assertThat(captor.getValue().period()).isEqualTo(PeriodQuery.empty());
		assertThat(captor.getValue().type()).isNull();
	}

	@Test
	void listPassesYearMonthAndType() throws Exception {
		when(listCategories.listCategories(any())).thenReturn(List.of());
		mockMvc.perform(get(URL).param("yearMonth", "2026-12").param("type", "EXPENSE")).andExpect(status().isOk());
		ArgumentCaptor<ListCategoriesQuery> captor = ArgumentCaptor.forClass(ListCategoriesQuery.class);
		verify(listCategories).listCategories(captor.capture());
		assertThat(captor.getValue().period()).isEqualTo(PeriodQuery.ofMonth(YearMonth.of(2026, 12)));
		assertThat(captor.getValue().type()).isEqualTo(TransactionType.EXPENSE);
	}

	@Test
	void listPassesFromAndTo() throws Exception {
		when(listCategories.listCategories(any())).thenReturn(List.of());
		mockMvc.perform(get(URL).param("from", "2026-12-01").param("to", "2026-12-15")).andExpect(status().isOk());
		ArgumentCaptor<ListCategoriesQuery> captor = ArgumentCaptor.forClass(ListCategoriesQuery.class);
		verify(listCategories).listCategories(captor.capture());
		assertThat(captor.getValue().period())
				.isEqualTo(PeriodQuery.ofRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15)));
	}

	@Test
	void listWithUnknownTypeReturns400() throws Exception {
		mockMvc.perform(get(URL).param("type", "FOO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(listCategories);
	}

	@Test
	void listWithMalformedYearMonthReturns400() throws Exception {
		mockMvc.perform(get(URL).param("yearMonth", "2026-13"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}

	// ---------- create ----------

	@Test
	void createReturns201WithLocationAndBody() throws Exception {
		when(createCategory.create(any())).thenReturn(
				Fixtures.category("3f2b8c1d9e7a4b6c8d0e1f2a3b4c5d6e", TransactionType.EXPENSE, "Salud", "#AA00FF", 5));
		send(post(URL), "{\"name\":\"Salud\",\"type\":\"EXPENSE\",\"color\":\"#AA00FF\"}")
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", "/api/v1/categories/EXPENSE/3f2b8c1d9e7a4b6c8d0e1f2a3b4c5d6e"))
				.andExpect(jsonPath("$.code").value("3f2b8c1d9e7a4b6c8d0e1f2a3b4c5d6e"))
				.andExpect(jsonPath("$.name").value("Salud"))
				.andExpect(jsonPath("$.type").value("EXPENSE"))
				.andExpect(jsonPath("$.color").value("#AA00FF"));
		ArgumentCaptor<CreateCategoryCommand> captor = ArgumentCaptor.forClass(CreateCategoryCommand.class);
		verify(createCategory).create(captor.capture());
		assertThat(captor.getValue().type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(captor.getValue().name().value()).isEqualTo("Salud");
		assertThat(captor.getValue().color().value()).isEqualTo("#AA00FF");
	}

	@ParameterizedTest
	@ValueSource(strings = {"#aa00ff", "AA00FF", "#AA00F", "#GG00FF", "#AA00FF0", ""})
	void createWithInvalidColorReturns400(String color) throws Exception {
		send(post(URL), "{\"name\":\"Salud\",\"type\":\"EXPENSE\",\"color\":\"" + color + "\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(createCategory);
	}

	@Test
	void createWithEmptyNameReturns400() throws Exception {
		send(post(URL), "{\"name\":\"\",\"type\":\"EXPENSE\",\"color\":\"#AA00FF\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(createCategory);
	}

	@Test
	void createWithTooLongNameReturns400() throws Exception {
		send(post(URL), "{\"name\":\"" + "a".repeat(61) + "\",\"type\":\"EXPENSE\",\"color\":\"#AA00FF\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(createCategory);
	}

	@Test
	void createWithBlankOnlyNameReturns400FromDomain() throws Exception {
		send(post(URL), "{\"name\":\"   \",\"type\":\"EXPENSE\",\"color\":\"#AA00FF\"}")
				.andExpect(status().isBadRequest());
		verifyNoInteractions(createCategory);
	}

	@Test
	void createWithMissingFieldsReturns400() throws Exception {
		send(post(URL), "{\"name\":\"Salud\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(createCategory);
	}

	@Test
	void createWithInvalidTypeReturns400() throws Exception {
		send(post(URL), "{\"name\":\"Salud\",\"type\":\"FOO\",\"color\":\"#AA00FF\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(createCategory);
	}

	@Test
	void createDuplicateReturns409() throws Exception {
		when(createCategory.create(any()))
				.thenThrow(new CategoryAlreadyExistsException("An EXPENSE category named Salud already exists"));
		send(post(URL), "{\"name\":\"Salud\",\"type\":\"EXPENSE\",\"color\":\"#AA00FF\"}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.code").value("CATEGORY_ALREADY_EXISTS"))
				.andExpect(jsonPath("$.instance").value(URL));
	}

	// ---------- update ----------

	@Test
	void updateReturns200WithBody() throws Exception {
		when(updateCategory.update(any())).thenReturn(
				Fixtures.category("GROCERIES", TransactionType.EXPENSE, "Gastos Medicos", "#112233", 1));
		send(patch(ITEM), "{\"name\":\"Gastos Medicos\",\"color\":\"#112233\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.code").value("GROCERIES"))
				.andExpect(jsonPath("$.name").value("Gastos Medicos"))
				.andExpect(jsonPath("$.color").value("#112233"));
		ArgumentCaptor<UpdateCategoryCommand> captor = ArgumentCaptor.forClass(UpdateCategoryCommand.class);
		verify(updateCategory).update(captor.capture());
		assertThat(captor.getValue().key().code().value()).isEqualTo("GROCERIES");
		assertThat(captor.getValue().key().type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(captor.getValue().name().value()).isEqualTo("Gastos Medicos");
		assertThat(captor.getValue().color().value()).isEqualTo("#112233");
	}

	@Test
	void updateWithOnlyNameLeavesColorEmpty() throws Exception {
		when(updateCategory.update(any())).thenReturn(Fixtures.groceries());
		send(patch(ITEM), "{\"name\":\"Nuevo\"}").andExpect(status().isOk());
		ArgumentCaptor<UpdateCategoryCommand> captor = ArgumentCaptor.forClass(UpdateCategoryCommand.class);
		verify(updateCategory).update(captor.capture());
		assertThat(captor.getValue().name()).isNotNull();
		assertThat(captor.getValue().color()).isNull();
	}

	@Test
	void updateWithOnlyColorLeavesNameEmpty() throws Exception {
		when(updateCategory.update(any())).thenReturn(Fixtures.groceries());
		send(patch(ITEM), "{\"color\":\"#112233\"}").andExpect(status().isOk());
		ArgumentCaptor<UpdateCategoryCommand> captor = ArgumentCaptor.forClass(UpdateCategoryCommand.class);
		verify(updateCategory).update(captor.capture());
		assertThat(captor.getValue().name()).isNull();
		assertThat(captor.getValue().color()).isNotNull();
	}

	@ParameterizedTest
	@ValueSource(strings = {"{}", "{\"type\":\"EXPENSE\"}", "{\"code\":\"X\"}", "{\"type\":\"INCOME\",\"code\":\"X\"}"})
	void updateWithoutNameNorColorReturns400(String body) throws Exception {
		send(patch(ITEM), body)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(updateCategory);
	}

	@Test
	void updateWithInvalidColorReturns400() throws Exception {
		send(patch(ITEM), "{\"color\":\"red\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(updateCategory);
	}

	@Test
	void updateWithEmptyNameReturns400() throws Exception {
		send(patch(ITEM), "{\"name\":\"\"}").andExpect(status().isBadRequest());
		verifyNoInteractions(updateCategory);
	}

	@Test
	void updateWithBlankOnlyNameReturns400() throws Exception {
		send(patch(ITEM), "{\"name\":\"   \"}").andExpect(status().isBadRequest());
		verifyNoInteractions(updateCategory);
	}

	@Test
	void updateWithInvalidTypeInPathReturns400() throws Exception {
		send(patch(URL + "/FOO/GROCERIES"), "{\"name\":\"x\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(updateCategory);
	}

	@Test
	void updateUnknownCategoryReturns404() throws Exception {
		when(updateCategory.update(any())).thenThrow(new CategoryNotFoundException("No EXPENSE category GROCERIES"));
		send(patch(ITEM), "{\"name\":\"x\"}")
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"))
				.andExpect(jsonPath("$.instance").value(ITEM));
	}

	@Test
	void updateRenameClashReturns409() throws Exception {
		when(updateCategory.update(any())).thenThrow(new CategoryAlreadyExistsException("already exists"));
		send(patch(ITEM), "{\"name\":\"x\"}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_ALREADY_EXISTS"));
	}

	/** Un code de path en blanco hace que CategoryCode lance IllegalArgumentException (ver informe del tester). */
	@Test
	void updateWithBlankCodeInPathShouldNotBe500() throws Exception {
		send(patch(java.net.URI.create(URL + "/EXPENSE/%20")), "{\"name\":\"x\"}")
				.andExpect(status().is4xxClientError());
		verifyNoInteractions(updateCategory);
	}

	// ---------- delete ----------

	@Test
	void deleteReturns204AndDefaultsDeleteTransactionsToFalse() throws Exception {
		mockMvc.perform(delete(ITEM)).andExpect(status().isNoContent());
		ArgumentCaptor<DeleteCategoryCommand> captor = ArgumentCaptor.forClass(DeleteCategoryCommand.class);
		verify(deleteCategory).delete(captor.capture());
		assertThat(captor.getValue().deleteTransactions()).isFalse();
		assertThat(captor.getValue().key().code().value()).isEqualTo("GROCERIES");
		assertThat(captor.getValue().key().type()).isEqualTo(TransactionType.EXPENSE);
	}

	@Test
	void deleteWithDeleteTransactionsTruePassesTrue() throws Exception {
		mockMvc.perform(delete(ITEM).param("deleteTransactions", "true")).andExpect(status().isNoContent());
		ArgumentCaptor<DeleteCategoryCommand> captor = ArgumentCaptor.forClass(DeleteCategoryCommand.class);
		verify(deleteCategory).delete(captor.capture());
		assertThat(captor.getValue().deleteTransactions()).isTrue();
	}

	@Test
	void deleteWithDeleteTransactionsFalsePassesFalse() throws Exception {
		mockMvc.perform(delete(ITEM).param("deleteTransactions", "false")).andExpect(status().isNoContent());
		ArgumentCaptor<DeleteCategoryCommand> captor = ArgumentCaptor.forClass(DeleteCategoryCommand.class);
		verify(deleteCategory).delete(captor.capture());
		assertThat(captor.getValue().deleteTransactions()).isFalse();
	}

	@Test
	void deleteWithNonBooleanParamReturns400() throws Exception {
		mockMvc.perform(delete(ITEM).param("deleteTransactions", "maybe"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verify(deleteCategory, never()).delete(any());
	}

	@Test
	void deleteWithInvalidTypeInPathReturns400() throws Exception {
		mockMvc.perform(delete(URL + "/FOO/GROCERIES"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
		verifyNoInteractions(deleteCategory);
	}

	@Test
	void deleteUnknownCategoryReturns404() throws Exception {
		org.mockito.Mockito.doThrow(new CategoryNotFoundException("nf")).when(deleteCategory).delete(any());
		mockMvc.perform(delete(ITEM))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("CATEGORY_NOT_FOUND"))
				.andExpect(jsonPath("$.instance").value(ITEM));
	}

	@Test
	void deleteCategoryInUseReturns409() throws Exception {
		org.mockito.Mockito.doThrow(new CategoryInUseException("in use")).when(deleteCategory).delete(any());
		mockMvc.perform(delete(ITEM))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));
	}

	@Test
	void deleteWithBlankCodeInPathShouldNotBe500() throws Exception {
		mockMvc.perform(delete(java.net.URI.create(URL + "/EXPENSE/%20"))).andExpect(status().is4xxClientError());
		verifyNoInteractions(deleteCategory);
	}
}
