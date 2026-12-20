package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.category.CategoryName;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;

public record CreateCategoryCommand(TransactionType type, CategoryName name, HexColor color) {

    public CreateCategoryCommand {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(color, "color");
    }
}
