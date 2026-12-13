package com.myexpenses.monolith.infrastructure.persistence.mapper;

import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionFactory;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import java.time.Clock;
import java.util.Currency;
import org.springframework.stereotype.Component;

@Component
public class TransactionEntityMapper {

    /** The clock is irrelevant for restore(); it is only required by the factory constructor. */
    private final TransactionFactory factory = new TransactionFactory(Clock.systemUTC());

    public TransactionEntity toEntity(Transaction tx) {
        TransactionEntity e = new TransactionEntity();
        e.setId(tx.id().value());
        e.setType(tx.type());
        e.setAmount(tx.amount().amount());
        e.setCurrency(tx.amount().currency().getCurrencyCode());
        e.setCategoryCode(tx.categoryCode().value());
        e.setDescription(tx.description().value());
        e.setDate(tx.date());
        e.setCreatedAt(tx.createdAt());
        return e;
    }

    public Transaction toDomain(TransactionEntity e) {
        return factory.restore(
                new TransactionId(e.getId()),
                e.getType(),
                new Money(e.getAmount(), Currency.getInstance(e.getCurrency().trim())),
                new CategoryCode(e.getCategoryCode()),
                new Description(e.getDescription()),
                e.getDate(),
                e.getCreatedAt());
    }
}
