package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ListCategoriesUseCaseTest {

	@Mock
	CategoryPersistencePort port;

	@Test
	void returnsCatalogWithEightCategoriesOrdered() {
		when(port.findAll()).thenReturn(seed());

		CategoryCatalog catalog = new ListCategoriesUseCase(new CategoryCatalogService(port)).listCategories();

		verify(port).findAll();
		assertThat(catalog.byType(TransactionType.INCOME)).extracting(c -> c.key().code().value())
				.containsExactly("SALARY", "FREELANCE", "INVESTMENTS");
		assertThat(catalog.byType(TransactionType.EXPENSE)).extracting(c -> c.key().code().value())
				.containsExactly("HOUSING", "GROCERIES", "LEISURE", "TRANSPORT", "UTILITIES");
	}
}
