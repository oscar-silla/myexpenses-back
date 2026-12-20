package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;

public final class CategoryFactory {

    private final CategoryCodeGenerator codeGenerator;

    public CategoryFactory(CategoryCodeGenerator codeGenerator) {
        this.codeGenerator = Objects.requireNonNull(codeGenerator, "codeGenerator");
    }

    public Category create(TransactionType type, CategoryName name, HexColor color, int sortOrder) {
        Objects.requireNonNull(name, "name");
        return new Category(new CategoryKey(codeGenerator.generate(), type), name.value(), color, sortOrder);
    }

    public static Category restore(CategoryKey key, String name, HexColor color, int sortOrder) {
        return new Category(key, name, color, sortOrder);
    }
}
