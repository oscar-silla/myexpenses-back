package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.category.CategoryKey;
import java.util.Objects;

public record DeleteCategoryCommand(CategoryKey key, boolean deleteTransactions) {

    public DeleteCategoryCommand {
        Objects.requireNonNull(key, "key");
    }
}
