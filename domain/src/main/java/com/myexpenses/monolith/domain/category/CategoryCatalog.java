package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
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
        return find(key).orElseThrow(() -> new CategoryNotFoundException(notFoundMessage(key)));
    }

    public void ensureNameAvailable(TransactionType type, CategoryName name) {
        ensureNameAvailable(type, name, null);
    }

    public void ensureNameAvailable(TransactionType type, CategoryName name, CategoryKey excluded) {
        boolean taken = byKey.values().stream()
                .filter(category -> category.accepts(type))
                .filter(category -> !category.key().equals(excluded))
                .anyMatch(category -> new CategoryName(category.name()).sameNameAs(name));
        if (taken) {
            throw new CategoryAlreadyExistsException(
                    "Category already exists for type " + type + ": " + name.value());
        }
    }

    public int nextSortOrder(TransactionType type) {
        return byKey.values().stream()
                .filter(category -> category.accepts(type))
                .mapToInt(Category::sortOrder)
                .max()
                .orElse(0) + 1;
    }

    public List<Category> byType(TransactionType type) {
        return byKey.values().stream()
                .filter(category -> category.accepts(type))
                .sorted(Comparator.comparingInt(Category::sortOrder))
                .toList();
    }

    private static String notFoundMessage(CategoryKey key) {
        return "Category not found: " + key.code().value() + " (" + key.type() + ")";
    }
}
