package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.code;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.model.DeleteCategoryCommand;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.exception.CategoryInUseException;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteCategoryUseCaseTest {

	static final CategoryKey HOUSING = new CategoryKey(code("HOUSING"), TransactionType.EXPENSE);

	@Mock
	CategoryPersistencePort categoryPort;

	@Mock
	TransactionPersistencePort transactionPort;

	DeleteCategoryUseCase useCase;

	@BeforeEach
	void setUp() {
		useCase = new DeleteCategoryUseCase(new CategoryCatalogService(categoryPort), categoryPort, transactionPort);
	}

	@Test
	void deletesCategoryWithoutTransactions() {
		when(categoryPort.findAll()).thenReturn(seed());
		when(transactionPort.existsByCategory(HOUSING)).thenReturn(false);

		useCase.delete(new DeleteCategoryCommand(HOUSING, false));

		verify(categoryPort).delete(HOUSING);
		verify(transactionPort, never()).deleteByCategory(HOUSING);
	}

	@Test
	void withTransactionsAndNoFlagThrowsInUseWithoutDeletingAnything() {
		when(categoryPort.findAll()).thenReturn(seed());
		when(transactionPort.existsByCategory(HOUSING)).thenReturn(true);

		assertThatThrownBy(() -> useCase.delete(new DeleteCategoryCommand(HOUSING, false)))
				.isInstanceOf(CategoryInUseException.class);

		verify(transactionPort, never()).deleteByCategory(HOUSING);
		verify(categoryPort, never()).delete(HOUSING);
	}

	@Test
	void withTransactionsAndFlagDeletesTransactionsThenCategory() {
		when(categoryPort.findAll()).thenReturn(seed());
		when(transactionPort.existsByCategory(HOUSING)).thenReturn(true);
		when(transactionPort.deleteByCategory(HOUSING)).thenReturn(3L);

		useCase.delete(new DeleteCategoryCommand(HOUSING, true));

		InOrder order = inOrder(transactionPort, categoryPort);
		order.verify(transactionPort).deleteByCategory(HOUSING);
		order.verify(categoryPort).delete(HOUSING);
	}

	@Test
	void unknownCategoryThrowsNotFound() {
		CategoryKey unknown = new CategoryKey(code("NOPE"), TransactionType.EXPENSE);
		when(categoryPort.findAll()).thenReturn(seed());

		assertThatThrownBy(() -> useCase.delete(new DeleteCategoryCommand(unknown, true)))
				.isInstanceOf(CategoryNotFoundException.class);

		verifyNoInteractions(transactionPort);
		verify(categoryPort, never()).delete(unknown);
	}
}
