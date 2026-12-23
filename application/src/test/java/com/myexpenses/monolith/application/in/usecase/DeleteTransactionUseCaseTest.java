package com.myexpenses.monolith.application.in.usecase;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteTransactionUseCaseTest {

	@Mock
	TransactionPersistencePort transactions;

	@Test
	void deletesExistingTransaction() {
		TransactionId id = TransactionId.newId();
		when(transactions.delete(id)).thenReturn(true);

		new DeleteTransactionUseCase(transactions).delete(id);

		verify(transactions).delete(id);
	}

	@Test
	void unknownTransactionThrowsNotFound() {
		TransactionId id = TransactionId.newId();
		when(transactions.delete(id)).thenReturn(false);

		assertThatThrownBy(() -> new DeleteTransactionUseCase(transactions).delete(id))
				.isInstanceOf(TransactionNotFoundException.class)
				.hasMessageContaining(id.value().toString());
	}
}
