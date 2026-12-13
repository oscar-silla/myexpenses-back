package com.myexpenses.monolith.infrastructure.persistence.adapter;

import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.statistics.CategoryTotal;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.repository.TransactionJpaRepository;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Profile("!nodb")
@Component
@RequiredArgsConstructor
public class JpaTransactionStatisticsPersistenceAdapter implements TransactionStatisticsPersistencePort {

    private final TransactionJpaRepository repository;

    @Override
    @Transactional(readOnly = true)
    public Map<TransactionType, Money> sumByType(DateRange range) {
        log.debug("Summing by type from={} to={}", range.from(), range.to());
        Map<TransactionType, Money> result = new EnumMap<>(TransactionType.class);
        repository.sumGroupedByType(range.from(), range.to())
                .forEach(row -> result.put(row.type(), Money.eur(row.total())));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryTotal> sumByCategory(DateRange range, TransactionType type) {
        log.debug("Summing by category from={} to={} type={}", range.from(), range.to(), type);
        return repository.sumGroupedByCategory(range.from(), range.to(), type).stream()
                .map(row -> new CategoryTotal(new CategoryCode(row.categoryCode()), Money.eur(row.total())))
                .toList();
    }
}
