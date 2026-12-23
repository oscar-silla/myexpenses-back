package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.code;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.eur;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import com.myexpenses.monolith.application.in.model.UpdateTransactionCommand;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateTransactionUseCaseTest {

	static final TransactionId ID = TransactionId.newId();
	static final Instant CREATED = Instant.parse("2026-12-01T10:00:00Z");
	static final Transaction EXISTING = new Transaction(ID, TransactionType.EXPENSE, eur("10.00"), code("GROCERIES"),
			new Description("Pan"), LocalDate.of(2026, 12, 1), CREATED);

	@Mock
	CategoryPersistencePort categories;
	@Mock
	TransactionPersistencePort transactions;

	private UpdateTransactionUseCase useCase() {
		return new UpdateTransactionUseCase(new CategoryCatalogService(categories), transactions);
	}

	private static UpdateTransactionCommand command(TransactionType type, String category) {
		return new UpdateTransactionCommand(ID, type, eur("25.50"), code(category), new Description("Nuevo"),
				LocalDate.of(2026, 11, 15));
	}

	@Test
	void updatesEveryFieldKeepingIdAndCreatedAt() {
		when(transactions.findById(ID)).thenReturn(Optional.of(EXISTING));
		when(categories.findAll()).thenReturn(seed());
		when(transactions.update(any())).thenReturn(true);

		TransactionView view = useCase().update(command(TransactionType.INCOME, "SALARY"));

		Transaction expected = new Transaction(ID, TransactionType.INCOME, eur("25.50"), code("SALARY"),
				new Description("Nuevo"), LocalDate.of(2026, 11, 15), CREATED);
		verify(transactions).update(expected);
		verify(transactions, never()).save(any());
		assertThat(view.transaction()).isEqualTo(expected);
		assertThat(view.category().key()).isEqualTo(expected.categoryKey());
	}

	@Test
	void unknownTransactionPrevailsOverUnknownCategory() {
		when(transactions.findById(ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> useCase().update(command(TransactionType.EXPENSE, "NOPE")))
				.isInstanceOf(TransactionNotFoundException.class);
		verify(transactions, never()).update(any());
	}

	@Test
	void unknownCategoryThrowsAndWritesNothing() {
		when(transactions.findById(ID)).thenReturn(Optional.of(EXISTING));
		when(categories.findAll()).thenReturn(seed());

		assertThatThrownBy(() -> useCase().update(command(TransactionType.EXPENSE, "NOPE")))
				.isInstanceOf(CategoryNotFoundException.class);
		verify(transactions, never()).update(any());
	}

	@Test
	void categoryOfOtherTypeThrowsAndWritesNothing() {
		when(transactions.findById(ID)).thenReturn(Optional.of(EXISTING));
		when(categories.findAll()).thenReturn(seed());

		assertThatThrownBy(() -> useCase().update(command(TransactionType.EXPENSE, "SALARY")))
				.isInstanceOf(CategoryNotFoundException.class);
		verify(transactions, never()).update(any());
	}

	@Test
	void transactionDeletedDuringTheEditionThrowsNotFound() {
		when(transactions.findById(ID)).thenReturn(Optional.of(EXISTING));
		when(categories.findAll()).thenReturn(seed());
		when(transactions.update(any())).thenReturn(false);

		assertThatThrownBy(() -> useCase().update(command(TransactionType.EXPENSE, "LEISURE")))
				.isInstanceOf(TransactionNotFoundException.class);
		verify(transactions, never()).save(any());
	}
}
