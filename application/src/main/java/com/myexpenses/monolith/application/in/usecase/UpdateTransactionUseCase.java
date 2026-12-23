package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.model.UpdateTransactionCommand;
import com.myexpenses.monolith.application.in.port.UpdateTransactionInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class UpdateTransactionUseCase implements UpdateTransactionInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final TransactionPersistencePort transactionPersistencePort;

    public UpdateTransactionUseCase(
            CategoryCatalogService categoryCatalogService,
            TransactionPersistencePort transactionPersistencePort) {
        this.categoryCatalogService = categoryCatalogService;
        this.transactionPersistencePort = transactionPersistencePort;
    }

    @Override
    public TransactionView update(UpdateTransactionCommand command) {
        TransactionId id = command.id();
        log.info("Updating transaction id={} type={} category={}",
                id.value(), command.type(), command.categoryCode().value());
        Transaction current = transactionPersistencePort.findById(id)
                .orElseThrow(() -> notFound(id));
        Category category = categoryCatalogService.loadCatalog()
                .getRequired(new CategoryKey(command.categoryCode(), command.type()));
        Transaction edited = current.edit(category, command.amount(), command.description(), command.date());
        if (!transactionPersistencePort.update(edited)) {
            throw notFound(id);
        }
        log.info("Transaction updated id={} type={} category={}",
                id.value(), edited.type(), edited.categoryCode().value());
        return new TransactionView(edited, category);
    }

    private static TransactionNotFoundException notFound(TransactionId id) {
        return new TransactionNotFoundException("Transaction not found: " + id.value());
    }
}
