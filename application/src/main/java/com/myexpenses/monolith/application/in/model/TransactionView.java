package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.transaction.Transaction;
import java.util.Objects;

public record TransactionView(Transaction transaction, Category category) {

    public TransactionView {
        Objects.requireNonNull(transaction, "transaction");
        Objects.requireNonNull(category, "category");
    }
}
