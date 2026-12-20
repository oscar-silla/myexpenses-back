package com.myexpenses.monolith.application.out.port;

import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.List;

/** Read port: categories with their activity (count and total) within a period. */
public interface CategoryQueryPersistencePort {

    /**
     * @param type transaction type filter; nullable (null means both types)
     */
    List<CategoryActivity> findWithActivity(DateRange range, TransactionType type);
}
