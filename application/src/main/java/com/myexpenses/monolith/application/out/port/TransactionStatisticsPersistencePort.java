package com.myexpenses.monolith.application.out.port;

import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.statistics.CategoryTotal;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.List;
import java.util.Map;

public interface TransactionStatisticsPersistencePort {

    Map<TransactionType, Money> sumByType(DateRange range);

    List<CategoryTotal> sumByCategory(DateRange range, TransactionType type);
}
