package com.myexpenses.monolith.application.out.port;

import com.myexpenses.monolith.domain.category.Category;
import java.util.List;

public interface CategoryPersistencePort {

    List<Category> findAll();
}
