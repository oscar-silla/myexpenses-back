package com.myexpenses.monolith.application.out.port;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Optional;

public interface TransactionPersistencePort {

    Transaction save(Transaction transaction);

    /** Ordered by date desc, createdAt desc, id desc. */
    PageResult<Transaction> findByPeriod(DateRange range, Optional<TransactionType> type, PageQuery pageQuery);
}
