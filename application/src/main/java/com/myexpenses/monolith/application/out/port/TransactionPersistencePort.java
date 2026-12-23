package com.myexpenses.monolith.application.out.port;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Optional;

public interface TransactionPersistencePort {

    Transaction save(Transaction transaction);

    Optional<Transaction> findById(TransactionId id);

    /**
     * Overwrites every field except id and createdAt. Never inserts.
     *
     * @return false if the transaction no longer exists
     */
    boolean update(Transaction transaction);

    /** @return false if the transaction did not exist */
    boolean delete(TransactionId id);

    /** All types. Ordered by date desc, createdAt desc, id desc. */
    PageResult<Transaction> findByPeriod(DateRange range, PageQuery pageQuery);

    /** Only the given type. Ordered by date desc, createdAt desc, id desc. */
    PageResult<Transaction> findByPeriodAndType(DateRange range, TransactionType type, PageQuery pageQuery);

    boolean existsByCategory(CategoryKey key);

    /** Deletes every transaction of the category and returns how many were removed. */
    long deleteByCategory(CategoryKey key);
}
