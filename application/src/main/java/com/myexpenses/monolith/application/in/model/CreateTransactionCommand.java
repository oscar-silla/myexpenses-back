package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.time.LocalDate;
import java.util.Objects;

/** {@code date} is nullable: when absent, today is used. */
public record CreateTransactionCommand(
        TransactionType type, Money amount, CategoryCode categoryCode, Description description, LocalDate date) {

    public CreateTransactionCommand {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(categoryCode, "categoryCode");
        Objects.requireNonNull(description, "description");
    }
}
