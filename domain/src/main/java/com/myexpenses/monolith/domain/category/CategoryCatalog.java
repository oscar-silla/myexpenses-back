package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class CategoryCatalog {

    private final Map<CategoryKey, Category> byKey;

    public CategoryCatalog(List<Category> categories) {
        this.byKey = categories.stream().collect(Collectors.toUnmodifiableMap(Category::key, Function.identity()));
    }

    public Optional<Category> find(CategoryKey key) {
        return Optional.ofNullable(byKey.get(key));
    }

    public Category getRequired(CategoryKey key) {
        return find(key).orElseThrow(() -> new CategoryNotFoundException(
                "Category not found: " + key.code().value() + " (" + key.type() + ")"));
    }

    public List<Category> byType(TransactionType type) {
        return byKey.values().stream()
                .filter(category -> category.accepts(type))
                .sorted(Comparator.comparingInt(Category::sortOrder))
                .toList();
    }
}
