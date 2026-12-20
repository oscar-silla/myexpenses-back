package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.CreateCategoryCommand;
import com.myexpenses.monolith.application.in.port.CreateCategoryInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.category.CategoryFactory;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class CreateCategoryUseCase implements CreateCategoryInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final CategoryPersistencePort categoryPersistencePort;
    private final CategoryFactory categoryFactory;

    public CreateCategoryUseCase(
            CategoryCatalogService categoryCatalogService,
            CategoryPersistencePort categoryPersistencePort,
            CategoryFactory categoryFactory) {
        this.categoryCatalogService = categoryCatalogService;
        this.categoryPersistencePort = categoryPersistencePort;
        this.categoryFactory = categoryFactory;
    }

    @Override
    public Category create(CreateCategoryCommand command) {
        log.info("Creating category type={} name={}", command.type(), command.name().value());
        CategoryCatalog catalog = categoryCatalogService.loadCatalog();
        catalog.ensureNameAvailable(command.type(), command.name());
        Category category = categoryFactory.create(
                command.type(), command.name(), command.color(), catalog.nextSortOrder(command.type()));
        Category saved = categoryPersistencePort.save(category);
        log.info("Category created type={} code={} name={}",
                saved.key().type(), saved.key().code().value(), saved.name());
        return saved;
    }
}
