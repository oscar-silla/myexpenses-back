package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.domain.category.CategoryCatalog;

public interface ListCategoriesInputPort {

    CategoryCatalog listCategories();
}
