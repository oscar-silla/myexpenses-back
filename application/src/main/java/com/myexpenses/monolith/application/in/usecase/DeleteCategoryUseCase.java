package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.DeleteCategoryCommand;
import com.myexpenses.monolith.application.in.port.DeleteCategoryInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.exception.CategoryInUseException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@UseCase
public class DeleteCategoryUseCase implements DeleteCategoryInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final CategoryPersistencePort categoryPersistencePort;
    private final TransactionPersistencePort transactionPersistencePort;

    public DeleteCategoryUseCase(
            CategoryCatalogService categoryCatalogService,
            CategoryPersistencePort categoryPersistencePort,
            TransactionPersistencePort transactionPersistencePort) {
        this.categoryCatalogService = categoryCatalogService;
        this.categoryPersistencePort = categoryPersistencePort;
        this.transactionPersistencePort = transactionPersistencePort;
    }

    @Override
    @Transactional
    public void delete(DeleteCategoryCommand command) {
        CategoryKey key = command.key();
        log.info("Deleting category type={} code={} deleteTransactions={}",
                key.type(), key.code().value(), command.deleteTransactions());
        Category category = categoryCatalogService.loadCatalog().getRequired(key);
        long deletedTransactions = 0;
        if (transactionPersistencePort.existsByCategory(key)) {
            if (!command.deleteTransactions()) {
                throw new CategoryInUseException("Category has transactions: "
                        + key.code().value() + " (" + key.type() + ")");
            }
            deletedTransactions = transactionPersistencePort.deleteByCategory(key);
        }
        categoryPersistencePort.delete(key);
        log.info("Category deleted type={} code={} name={} deletedTransactions={}",
                key.type(), key.code().value(), category.name(), deletedTransactions);
    }
}
