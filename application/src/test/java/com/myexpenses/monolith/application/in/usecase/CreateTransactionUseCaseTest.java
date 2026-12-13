package com.myexpenses.monolith.application.in.usecase;

import static com.myexpenses.monolith.application.in.usecase.UseCaseFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.in.model.CreateTransactionCommand;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateTransactionUseCaseTest {

	@Mock
	CategoryPersistencePort categoryPort;
	@Mock
	TransactionPersistencePort transactionPort;

	private CreateTransactionUseCase useCase(Clock clock) {
		return new CreateTransactionUseCase(new CategoryCatalogService(categoryPort), transactionPort,
				new TransactionFactory(clock));
	}

	@BeforeEach
	void setUp() {
		org.mockito.Mockito.lenient().when(categoryPort.findAll()).thenReturn(seed());
		org.mockito.Mockito.lenient().when(transactionPort.save(any(Transaction.class)))
				.thenAnswer(i -> i.getArgument(0));
	}

	private static CreateTransactionCommand cmd(TransactionType type, String code, LocalDate date) {
		return new CreateTransactionCommand(type, eur("42.50"), code(code), new Description("desc"), date);
	}

	@Test
	void respectsProvidedDateAndReturnsViewWithCategory() {
		LocalDate date = LocalDate.of(2026, 11, 5);

		TransactionView view = useCase(CLOCK).create(cmd(TransactionType.EXPENSE, "GROCERIES", date));

		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		verify(transactionPort).save(captor.capture());
		Transaction saved = captor.getValue();
		assertThat(saved.date()).isEqualTo(date);
		assertThat(saved.type()).isEqualTo(TransactionType.EXPENSE);
		assertThat(saved.categoryCode().value()).isEqualTo("GROCERIES");
		assertThat(saved.amount().isPositive()).isTrue();
		assertThat(saved.amount()).isEqualTo(eur("42.50"));
		assertThat(view.transaction()).isEqualTo(saved);
		assertThat(view.category().key().code().value()).isEqualTo("GROCERIES");
		assertThat(view.category().key().type()).isEqualTo(TransactionType.EXPENSE);
	}

	@Test
	void nullDateUsesTodayOfClock() {
		useCase(CLOCK).create(cmd(TransactionType.INCOME, "SALARY", null));

		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		verify(transactionPort).save(captor.capture());
		assertThat(captor.getValue().date()).isEqualTo(LocalDate.of(2026, 12, 13));
		assertThat(captor.getValue().type()).isEqualTo(TransactionType.INCOME);
	}

	@Test
	void nullDateOnDec31At2330UtcIsJan1InMadrid() {
		Clock edge = Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), MADRID);

		useCase(edge).create(cmd(TransactionType.EXPENSE, "HOUSING", null));

		ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
		verify(transactionPort).save(captor.capture());
		assertThat(captor.getValue().date()).isEqualTo(LocalDate.of(2027, 1, 1));
	}

	@Test
	void unknownCategoryFailsWithoutSaving() {
		assertThatThrownBy(() -> useCase(CLOCK).create(cmd(TransactionType.EXPENSE, "NOPE", null)))
				.isInstanceOf(CategoryNotFoundException.class);
		verify(transactionPort, never()).save(any());
	}

	@Test
	void crossedTypeFailsWithCategoryNotFoundWithoutSaving() {
		assertThatThrownBy(() -> useCase(CLOCK).create(cmd(TransactionType.EXPENSE, "SALARY", null)))
				.isInstanceOf(CategoryNotFoundException.class);
		assertThatThrownBy(() -> useCase(CLOCK).create(cmd(TransactionType.INCOME, "HOUSING", null)))
				.isInstanceOf(CategoryNotFoundException.class);
		verify(transactionPort, never()).save(any());
	}
}
