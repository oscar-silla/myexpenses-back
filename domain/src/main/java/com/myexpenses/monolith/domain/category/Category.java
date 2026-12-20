package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Objects;

public record Category(CategoryKey key, String name, HexColor color, int sortOrder) {

    public Category {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(color, "color");
    }

    public boolean accepts(TransactionType type) {
        return key.type() == type;
    }

    public Category rename(CategoryName newName) {
        Objects.requireNonNull(newName, "newName");
        return new Category(key, newName.value(), color, sortOrder);
    }

    public Category recolor(HexColor newColor) {
        Objects.requireNonNull(newColor, "newColor");
        return new Category(key, name, newColor, sortOrder);
    }
}
