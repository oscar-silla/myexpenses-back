package com.myexpenses.monolith.infrastructure.rest.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.Fixtures;
import com.myexpenses.monolith.infrastructure.rest.dto.Category;
import org.junit.jupiter.api.Test;

class CategoryRestMapperTest {

	private final CategoryRestMapper mapper = new CategoryRestMapper(new TransactionTypeMapper());

	@Test
	void withoutTypeReturnsIncomeFirstThenExpenseSortedBySortOrder() {
		var items = mapper.toResponse(Fixtures.catalog()).getItems();
		assertThat(items).extracting(Category::getCode)
				.containsExactly("SALARY", "FREELANCE", "RENT", "GROCERIES");
		assertThat(items).extracting(c -> c.getType().name())
				.containsExactly("INCOME", "INCOME", "EXPENSE", "EXPENSE");
	}

	@Test
	void withTypeReturnsOnlyThatType() {
		var expenses = mapper.toResponse(Fixtures.catalog(), TransactionType.EXPENSE).getItems();
		assertThat(expenses).extracting(Category::getCode).containsExactly("RENT", "GROCERIES");
		var incomes = mapper.toResponse(Fixtures.catalog(), TransactionType.INCOME).getItems();
		assertThat(incomes).extracting(Category::getCode).containsExactly("SALARY", "FREELANCE");
	}

	@Test
	void mapsFieldsOfEachCategory() {
		Category c = mapper.toResponse(Fixtures.catalog(), TransactionType.EXPENSE).getItems().get(1);
		assertThat(c.getCode()).isEqualTo("GROCERIES");
		assertThat(c.getName()).isEqualTo("Supermercado");
		assertThat(c.getColor()).isEqualTo("#22C55E");
	}
}
