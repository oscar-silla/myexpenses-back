package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.model.CreateCategoryCommand;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryFactory;
import com.myexpenses.monolith.domain.category.CategoryName;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateCategoryUseCaseTest {

	@Mock
	CategoryPersistencePort port;

	CreateCategoryUseCase useCase;

	@BeforeEach
	void setUp() {
		useCase = new CreateCategoryUseCase(new CategoryCatalogService(port), port,
				new CategoryFactory(() -> new CategoryCode("FIXEDCODE")));
	}

	@Test
	void createsCategoryWithGeneratedCodeAndNextSortOrder() {
		when(port.findAll()).thenReturn(seed());
		when(port.save(any(Category.class))).thenAnswer(i -> i.getArgument(0));

		Category created = useCase.create(new CreateCategoryCommand(
				TransactionType.EXPENSE, new CategoryName("Salud"), new HexColor("#ABCDEF")));

		ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
		verify(port).save(captor.capture());
		assertThat(captor.getValue()).isEqualTo(created);
		assertThat(created.key().code().value()).isEqualTo("FIXEDCODE");
		assertThat(created.key().type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(created.name()).isEqualTo("Salud");
		assertThat(created.color()).isEqualTo(new HexColor("#ABCDEF"));
		assertThat(created.sortOrder()).isEqualTo(6);
	}

	@Test
	void rejectsDuplicateNameIgnoringCaseAndAccents() {
		when(port.findAll()).thenReturn(seed());

		assertThatThrownBy(() -> useCase.create(new CreateCategoryCommand(
				TransactionType.EXPENSE, new CategoryName("  HÓUSING "), new HexColor("#ABCDEF"))))
				.isInstanceOf(CategoryAlreadyExistsException.class);
		verify(port, never()).save(any());
	}

	@Test
	void sameNameInOtherTypeIsValid() {
		when(port.findAll()).thenReturn(seed());
		when(port.save(any(Category.class))).thenAnswer(i -> i.getArgument(0));

		Category created = useCase.create(new CreateCategoryCommand(
				TransactionType.INCOME, new CategoryName("Housing"), new HexColor("#ABCDEF")));

		assertThat(created.key().type()).isEqualTo(TransactionType.INCOME);
		assertThat(created.sortOrder()).isEqualTo(4);
	}
}
