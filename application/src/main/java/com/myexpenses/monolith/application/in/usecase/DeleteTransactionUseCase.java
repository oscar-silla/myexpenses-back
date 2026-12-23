package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.port.DeleteTransactionInputPort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class DeleteTransactionUseCase implements DeleteTransactionInputPort {

    private final TransactionPersistencePort transactionPersistencePort;

    public DeleteTransactionUseCase(TransactionPersistencePort transactionPersistencePort) {
        this.transactionPersistencePort = transactionPersistencePort;
    }

    @Override
    public void delete(TransactionId id) {
        log.info("Deleting transaction id={}", id.value());
        if (!transactionPersistencePort.delete(id)) {
            throw new TransactionNotFoundException("Transaction not found: " + id.value());
        }
        log.info("Transaction deleted id={}", id.value());
    }
}
