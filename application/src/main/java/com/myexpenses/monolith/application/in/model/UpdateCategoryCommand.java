package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.CategoryName;
import com.myexpenses.monolith.domain.category.HexColor;
import java.util.Objects;

/**
 * Command to update a category.
 *
 * @param key   category identity
 * @param name  new name; nullable (null means no change)
 * @param color new color; nullable (null means no change)
 */
public record UpdateCategoryCommand(CategoryKey key, CategoryName name, HexColor color) {

    public UpdateCategoryCommand {
        Objects.requireNonNull(key, "key");
    }
}
