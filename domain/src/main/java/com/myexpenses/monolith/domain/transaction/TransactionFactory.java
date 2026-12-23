package com.myexpenses.monolith.domain.transaction;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.exception.CategoryTypeMismatchException;
import com.myexpenses.monolith.domain.shared.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

public class TransactionFactory {

    private final Clock clock;

    public TransactionFactory(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Creates a new transaction. {@code date} may be null, in which case today (per the clock's zone) is used.
     */
    public Transaction create(
            TransactionType type, Money amount, Category category, Description description, LocalDate date) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(category, "category");
        if (!category.accepts(type)) {
            throw new CategoryTypeMismatchException(
                    "Category " + category.key().code().value() + " does not accept type " + type);
        }
        LocalDate effectiveDate = date != null ? date : LocalDate.now(clock);
        Transaction.requireDateInRange(effectiveDate);
        return new Transaction(
                TransactionId.newId(),
                type,
                amount,
                category.key().code(),
                description,
                effectiveDate,
                Instant.now(clock));
    }

    /** Reconstruye una transaccion persistida; no genera id ni fechas. */
    public static Transaction restore(
            TransactionId id,
            TransactionType type,
            Money amount,
            CategoryCode categoryCode,
            Description description,
            LocalDate date,
            Instant createdAt) {
        return new Transaction(id, type, amount, categoryCode, description, date, createdAt);
    }
}
