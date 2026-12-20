package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.CreateCategoryCommand;
import com.myexpenses.monolith.domain.category.Category;

public interface CreateCategoryInputPort {

    Category create(CreateCategoryCommand command);
}
