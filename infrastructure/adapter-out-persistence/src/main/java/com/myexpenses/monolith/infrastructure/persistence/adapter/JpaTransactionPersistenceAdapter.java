package com.myexpenses.monolith.infrastructure.persistence.adapter;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import com.myexpenses.monolith.infrastructure.persistence.repository.TransactionJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Profile("!nodb")
@Component
@RequiredArgsConstructor
public class JpaTransactionPersistenceAdapter implements TransactionPersistencePort {

    private static final Sort ORDER = Sort.by(
            Sort.Order.desc("date"), Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final TransactionJpaRepository repository;
    private final TransactionEntityMapper mapper;

    @Override
    @Transactional
    public Transaction save(Transaction transaction) {
        log.debug("Persisting transaction id={}", transaction.id().value());
        TransactionEntity saved = repository.save(mapper.toEntity(transaction));
        log.info("Transaction persisted id={}", saved.getId());
        return mapper.toDomain(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Transaction> findByPeriod(
            DateRange range, Optional<TransactionType> type, PageQuery pageQuery) {
        log.debug("Querying transactions from={} to={} type={} page={} size={}",
                range.from(), range.to(), type.orElse(null), pageQuery.page(), pageQuery.size());
        Pageable pageable = PageRequest.of(pageQuery.page(), pageQuery.size(), ORDER);
        Page<TransactionEntity> page = type.isPresent()
                ? repository.findByDateBetweenAndType(range.from(), range.to(), type.get(), pageable)
                : repository.findByDateBetween(range.from(), range.to(), pageable);
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                pageQuery.page(),
                pageQuery.size(),
                page.getTotalElements());
    }
}
