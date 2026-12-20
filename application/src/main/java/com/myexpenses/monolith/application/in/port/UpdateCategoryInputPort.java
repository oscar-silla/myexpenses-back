package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.UpdateCategoryCommand;
import com.myexpenses.monolith.domain.category.Category;

public interface UpdateCategoryInputPort {

    Category update(UpdateCategoryCommand command);
}
