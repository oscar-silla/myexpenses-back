package com.myexpenses.monolith.infrastructure.persistence;

import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Helper de tests para construir transacciones de dominio. */
final class TestTx {

    static final Instant BASE = Instant.parse("2026-12-01T10:00:00Z");

    private TestTx() {
    }

    static Transaction tx(UUID id, TransactionType type, String amount, String category, String desc,
                          LocalDate date, Instant createdAt) {
        return new Transaction(new TransactionId(id), type, Money.eur(new BigDecimal(amount)),
                new CategoryCode(category), new Description(desc), date, createdAt);
    }

    static Transaction expense(String amount, String category, LocalDate date) {
        return tx(UUID.randomUUID(), TransactionType.EXPENSE, amount, category, "gasto", date, BASE);
    }

    static Transaction income(String amount, String category, LocalDate date) {
        return tx(UUID.randomUUID(), TransactionType.INCOME, amount, category, "ingreso", date, BASE);
    }
}
