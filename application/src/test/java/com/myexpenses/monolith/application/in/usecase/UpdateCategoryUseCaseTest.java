package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.code;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.model.UpdateCategoryCommand;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.CategoryName;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateCategoryUseCaseTest {

	static final CategoryKey HOUSING = new CategoryKey(code("HOUSING"), TransactionType.EXPENSE);

	@Mock
	CategoryPersistencePort port;

	UpdateCategoryUseCase useCase;

	@BeforeEach
	void setUp() {
		useCase = new UpdateCategoryUseCase(new CategoryCatalogService(port), port);
	}

	private Category stubbedUpdate() {
		when(port.findAll()).thenReturn(seed());
		when(port.update(any(Category.class))).thenAnswer(i -> i.getArgument(0));
		return null;
	}

	@Test
	void updatesOnlyName() {
		stubbedUpdate();

		Category result = useCase.update(new UpdateCategoryCommand(
				HOUSING, new CategoryName("Hogar"), null));

		assertThat(result.name()).isEqualTo("Hogar");
		assertThat(result.color()).isEqualTo(new HexColor("#112233"));
		assertThat(result.sortOrder()).isEqualTo(1);
		assertThat(result.key()).isEqualTo(HOUSING);
	}

	@Test
	void updatesNameAndColor() {
		stubbedUpdate();

		Category result = useCase.update(new UpdateCategoryCommand(
				HOUSING, new CategoryName("Hogar"), new HexColor("#FFFFFF")));

		assertThat(result.name()).isEqualTo("Hogar");
		assertThat(result.color()).isEqualTo(new HexColor("#FFFFFF"));
	}

	@Test
	void nullNameAndColorMeansNoChange() {
		stubbedUpdate();

		Category result = useCase.update(new UpdateCategoryCommand(HOUSING, null, null));

		assertThat(result.name()).isEqualTo("Housing");
		assertThat(result.color()).isEqualTo(new HexColor("#112233"));
	}

	@Test
	void updatesOnlyColor() {
		stubbedUpdate();

		Category result = useCase.update(new UpdateCategoryCommand(
				HOUSING, null, new HexColor("#FFFFFF")));

		assertThat(result.name()).isEqualTo("Housing");
		assertThat(result.color()).isEqualTo(new HexColor("#FFFFFF"));
	}

	@Test
	void unknownCategoryThrowsNotFound() {
		when(port.findAll()).thenReturn(seed());

		assertThatThrownBy(() -> useCase.update(new UpdateCategoryCommand(
				new CategoryKey(code("NOPE"), TransactionType.EXPENSE),
				new CategoryName("X"), null)))
				.isInstanceOf(CategoryNotFoundException.class);
		verify(port, never()).update(any());
	}

	@Test
	void renamingToNameOfAnotherCategoryThrowsConflict() {
		when(port.findAll()).thenReturn(seed());

		assertThatThrownBy(() -> useCase.update(new UpdateCategoryCommand(
				HOUSING, new CategoryName("groceries"), null)))
				.isInstanceOf(CategoryAlreadyExistsException.class);
		verify(port, never()).update(any());
	}

	@Test
	void renamingToVariantOfOwnNameIsValid() {
		stubbedUpdate();

		Category result = useCase.update(new UpdateCategoryCommand(
				HOUSING, new CategoryName("HOUSING"), null));

		assertThat(result.name()).isEqualTo("HOUSING");
	}
}
