package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.port.GetTransactionInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.exception.TransactionNotFoundException;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class GetTransactionUseCase implements GetTransactionInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final TransactionPersistencePort transactionPersistencePort;

    public GetTransactionUseCase(
            CategoryCatalogService categoryCatalogService,
            TransactionPersistencePort transactionPersistencePort) {
        this.categoryCatalogService = categoryCatalogService;
        this.transactionPersistencePort = transactionPersistencePort;
    }

    @Override
    public TransactionView get(TransactionId id) {
        log.info("Getting transaction id={}", id.value());
        Transaction transaction = transactionPersistencePort.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + id.value()));
        Category category = categoryCatalogService.loadCatalog().getRequired(transaction.categoryKey());
        log.info("Transaction found id={} type={} category={}",
                id.value(), transaction.type(), transaction.categoryCode().value());
        return new TransactionView(transaction, category);
    }
}
