package com.myexpenses.monolith.domain.transaction;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import com.myexpenses.monolith.domain.shared.Money;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public record Transaction(
        TransactionId id,
        TransactionType type,
        Money amount,
        CategoryCode categoryCode,
        Description description,
        LocalDate date,
        Instant createdAt) {

    public Transaction {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(categoryCode, "categoryCode");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(createdAt, "createdAt");
        if (!amount.isPositive()) {
            throw new InvalidAmountException("Amount must be greater than zero");
        }
    }

    public Transaction edit(Category category, Money amount, Description description, LocalDate date) {
        Objects.requireNonNull(category, "category");
        return new Transaction(
                id, category.key().type(), amount, category.key().code(), description, date, createdAt);
    }

    public CategoryKey categoryKey() {
        return new CategoryKey(categoryCode, type);
    }

    public Money signedAmount() {
        return type.sign().apply(amount);
    }
}
