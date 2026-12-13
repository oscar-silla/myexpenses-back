package com.myexpenses.monolith.application.in.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoryCatalogServiceTest {

	@Mock
	CategoryPersistencePort port;

	private static Category cat(String code, TransactionType type, int order) {
		return new Category(new CategoryKey(new CategoryCode(code), type), code, new HexColor("#112233"), order);
	}

	@Test
	void buildsCatalogFromFindAllAndOrdersByType() {
		when(port.findAll()).thenReturn(List.of(
				cat("TRANSPORT", TransactionType.EXPENSE, 4),
				cat("HOUSING", TransactionType.EXPENSE, 1),
				cat("SALARY", TransactionType.INCOME, 1),
				cat("GROCERIES", TransactionType.EXPENSE, 2)));

		CategoryCatalog catalog = new CategoryCatalogService(port).loadCatalog();

		verify(port).findAll();
		assertThat(catalog.byType(TransactionType.EXPENSE)).extracting(c -> c.key().code().value())
				.containsExactly("HOUSING", "GROCERIES", "TRANSPORT");
		assertThat(catalog.byType(TransactionType.INCOME)).hasSize(1);
		assertThat(catalog.find(new CategoryKey(new CategoryCode("SALARY"), TransactionType.EXPENSE))).isEmpty();
	}
}
