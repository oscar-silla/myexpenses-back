package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.code;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.eur;
import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.seed;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GetTransactionUseCaseTest {

	static final TransactionId ID = TransactionId.newId();
	static final Instant CREATED = Instant.parse("2026-12-01T10:00:00Z");
	static final Transaction EXISTING = new Transaction(ID, TransactionType.EXPENSE, eur("10.00"), code("GROCERIES"),
			new Description("Pan"), LocalDate.of(2026, 12, 1), CREATED);

	@Mock
	CategoryPersistencePort categories;
	@Mock
	TransactionPersistencePort transactions;

	private GetTransactionUseCase useCase() {
		return new GetTransactionUseCase(new CategoryCatalogService(categories), transactions);
	}

	@Test
	void returnsTransactionWithItsCategory() {
		when(transactions.findById(ID)).thenReturn(Optional.of(EXISTING));
		when(categories.findAll()).thenReturn(seed());

		TransactionView view = useCase().get(ID);

		assertThat(view.transaction()).isEqualTo(EXISTING);
		assertThat(view.category().key()).isEqualTo(EXISTING.categoryKey());
	}

	@Test
	void unknownTransactionThrowsNotFoundWithoutLoadingCategories() {
		when(transactions.findById(ID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> useCase().get(ID)).isInstanceOf(TransactionNotFoundException.class)
				.hasMessageContaining(ID.value().toString());
		verify(categories, never()).findAll();
	}
}
