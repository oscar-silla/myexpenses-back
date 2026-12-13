package com.myexpenses.monolith.application.in.service;

import com.myexpenses.monolith.application.common.stereotype.ApplicationService;
import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import lombok.extern.slf4j.Slf4j;

/** Loads the category catalog; shared by several use cases. */
@Slf4j
@ApplicationService
public class CategoryCatalogService {

    private final CategoryPersistencePort categoryPersistencePort;

    public CategoryCatalogService(CategoryPersistencePort categoryPersistencePort) {
        this.categoryPersistencePort = categoryPersistencePort;
    }

    public CategoryCatalog loadCatalog() {
        CategoryCatalog catalog = new CategoryCatalog(categoryPersistencePort.findAll());
        log.debug("Category catalog loaded");
        return catalog;
    }
}
