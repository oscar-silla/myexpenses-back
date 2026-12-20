package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.UpdateCategoryCommand;
import com.myexpenses.monolith.application.in.port.UpdateCategoryInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class UpdateCategoryUseCase implements UpdateCategoryInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final CategoryPersistencePort categoryPersistencePort;

    public UpdateCategoryUseCase(
            CategoryCatalogService categoryCatalogService, CategoryPersistencePort categoryPersistencePort) {
        this.categoryCatalogService = categoryCatalogService;
        this.categoryPersistencePort = categoryPersistencePort;
    }

    @Override
    public Category update(UpdateCategoryCommand command) {
        log.info("Updating category type={} code={} newName={} newColor={}",
                command.key().type(), command.key().code().value(),
                command.name() == null ? null : command.name().value(), command.color() != null);
        CategoryCatalog catalog = categoryCatalogService.loadCatalog();
        Category category = catalog.getRequired(command.key());
        if (command.name() != null) {
            catalog.ensureNameAvailable(command.key().type(), command.name(), command.key());
            category = category.rename(command.name());
        }
        if (command.color() != null) {
            category = category.recolor(command.color());
        }
        Category updated = categoryPersistencePort.update(category);
        log.info("Category updated type={} code={} name={}",
                updated.key().type(), updated.key().code().value(), updated.name());
        return updated;
    }
}
