package com.myexpenses.monolith.application.out.port;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryKey;
import java.util.List;

public interface CategoryPersistencePort {

    List<Category> findAll();

    Category save(Category category);

    Category update(Category category);

    void delete(CategoryKey key);
}
