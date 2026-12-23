package com.myexpenses.monolith.domain.transaction;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import com.myexpenses.monolith.domain.exception.InvalidTransactionDateException;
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

    public static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    public static final LocalDate MAX_DATE = LocalDate.of(2100, 12, 31);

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
        requireDateInRange(date);
        return new Transaction(
                id, category.key().type(), amount, category.key().code(), description, date, createdAt);
    }

    /**
     * Rango de fechas admitido al registrar o editar. No se aplica al reconstruir transacciones persistidas,
     * para que un dato antiguo fuera de rango siga siendo legible y corregible.
     */
    static void requireDateInRange(LocalDate date) {
        Objects.requireNonNull(date, "date");
        if (date.isBefore(MIN_DATE) || date.isAfter(MAX_DATE)) {
            throw new InvalidTransactionDateException("Date must be between " + MIN_DATE + " and " + MAX_DATE);
        }
    }

    public CategoryKey categoryKey() {
        return new CategoryKey(categoryCode, type);
    }

    public Money signedAmount() {
        return type.sign().apply(amount);
    }
}
