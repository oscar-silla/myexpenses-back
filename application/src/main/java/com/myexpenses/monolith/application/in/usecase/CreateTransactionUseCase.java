package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.CreateTransactionCommand;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.port.CreateTransactionInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class CreateTransactionUseCase implements CreateTransactionInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final TransactionPersistencePort transactionPersistencePort;
    private final TransactionFactory transactionFactory;

    public CreateTransactionUseCase(
            CategoryCatalogService categoryCatalogService,
            TransactionPersistencePort transactionPersistencePort,
            TransactionFactory transactionFactory) {
        this.categoryCatalogService = categoryCatalogService;
        this.transactionPersistencePort = transactionPersistencePort;
        this.transactionFactory = transactionFactory;
    }

    @Override
    public TransactionView create(CreateTransactionCommand command) {
        log.info("Creating transaction type={} category={}", command.type(), command.categoryCode().value());
        Category category = categoryCatalogService.loadCatalog()
                .getRequired(new CategoryKey(command.categoryCode(), command.type()));
        Transaction transaction = transactionFactory.create(
                command.type(), command.amount(), category, command.description(), command.date());
        Transaction saved = transactionPersistencePort.save(transaction);
        log.info("Transaction created id={} type={} category={}",
                saved.id(), saved.type(), saved.categoryCode().value());
        return new TransactionView(saved, category);
    }
}
