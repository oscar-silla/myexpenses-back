package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class ListCategoriesUseCase implements ListCategoriesInputPort {

    private final CategoryCatalogService categoryCatalogService;

    public ListCategoriesUseCase(CategoryCatalogService categoryCatalogService) {
        this.categoryCatalogService = categoryCatalogService;
    }

    @Override
    public CategoryCatalog listCategories() {
        log.info("Listing categories");
        CategoryCatalog catalog = categoryCatalogService.loadCatalog();
        log.info("Categories listed");
        return catalog;
    }
}
