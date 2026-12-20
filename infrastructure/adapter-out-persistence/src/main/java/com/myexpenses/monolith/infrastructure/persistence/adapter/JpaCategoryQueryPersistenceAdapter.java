package com.myexpenses.monolith.infrastructure.persistence.adapter;

import com.myexpenses.monolith.application.out.port.CategoryQueryPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryActivityMapper;
import com.myexpenses.monolith.infrastructure.persistence.repository.CategoryActivityJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Profile("!nodb")
@Component
@RequiredArgsConstructor
public class JpaCategoryQueryPersistenceAdapter implements CategoryQueryPersistencePort {

    private final CategoryActivityJpaRepository repository;
    private final CategoryActivityMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<CategoryActivity> findWithActivity(DateRange range, TransactionType type) {
        log.debug("Querying categories with activity from={} to={} type={}", range.from(), range.to(), type);
        List<TransactionType> types = type == null ? List.of(TransactionType.values()) : List.of(type);
        List<CategoryActivity> result = repository.findWithActivity(range.from(), range.to(), types).stream()
                .map(mapper::toDomain)
                .toList();
        log.debug("Loaded {} categories with activity", result.size());
        return result;
    }
}
