package com.myexpenses.monolith.infrastructure.rest.controller;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.error.ErrorStatusResolver;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CategoryController.class)
@Import({CategoryRestMapper.class, TransactionTypeMapper.class, ErrorStatusResolver.class})
class CategoryControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ListCategoriesInputPort listCategories;

	@BeforeEach
	void setUp() {
		when(listCategories.listCategories()).thenReturn(Fixtures.catalog());
	}

	@Test
	void withoutTypeReturnsIncomeFirstThenExpenseOrderedBySortOrder() throws Exception {
		mockMvc.perform(get("/api/v1/categories"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(4))
				.andExpect(jsonPath("$.items[0].code").value("SALARY"))
				.andExpect(jsonPath("$.items[0].type").value("INCOME"))
				.andExpect(jsonPath("$.items[0].name").value("Nomina"))
				.andExpect(jsonPath("$.items[0].color").value("#10B981"))
				.andExpect(jsonPath("$.items[1].code").value("FREELANCE"))
				.andExpect(jsonPath("$.items[1].type").value("INCOME"))
				.andExpect(jsonPath("$.items[2].code").value("RENT"))
				.andExpect(jsonPath("$.items[2].type").value("EXPENSE"))
				.andExpect(jsonPath("$.items[3].code").value("GROCERIES"))
				.andExpect(jsonPath("$.items[3].color").value("#22C55E"));
	}

	@Test
	void withTypeFiltersOnlyThatType() throws Exception {
		mockMvc.perform(get("/api/v1/categories").param("type", "EXPENSE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.items.length()").value(2))
				.andExpect(jsonPath("$.items[*].type").value(everyItem(is("EXPENSE"))))
				.andExpect(jsonPath("$.items[0].code").value("RENT"));
	}

	@Test
	void unknownTypeReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/categories").param("type", "FOO"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
	}
}
