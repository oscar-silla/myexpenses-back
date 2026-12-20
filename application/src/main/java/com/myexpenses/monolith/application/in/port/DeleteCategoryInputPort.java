package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.DeleteCategoryCommand;

public interface DeleteCategoryInputPort {

    void delete(DeleteCategoryCommand command);
}
