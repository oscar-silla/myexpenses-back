package com.myexpenses.monolith.infrastructure.persistence.adapter;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Optional;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import com.myexpenses.monolith.infrastructure.persistence.repository.TransactionJpaRepository;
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
    public Optional<Transaction> findById(TransactionId id) {
        log.debug("Querying transaction id={}", id.value());
        return repository.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    @Transactional
    public boolean update(Transaction transaction) {
        log.debug("Updating transaction id={}", transaction.id().value());
        TransactionEntity entity = mapper.toEntity(transaction);
        boolean updated = repository.updateById(
                entity.getId(),
                entity.getType(),
                entity.getAmount(),
                entity.getCurrency(),
                entity.getCategoryCode(),
                entity.getDescription(),
                entity.getDate()) > 0;
        log.info("Transaction update id={} updated={}", entity.getId(), updated);
        return updated;
    }

    @Override
    @Transactional
    public boolean delete(TransactionId id) {
        log.debug("Deleting transaction id={}", id.value());
        boolean deleted = repository.deleteByTransactionId(id.value()) > 0;
        log.info("Transaction delete id={} deleted={}", id.value(), deleted);
        return deleted;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Transaction> findByPeriod(DateRange range, PageQuery pageQuery) {
        log.debug("Querying transactions from={} to={} page={} size={}",
                range.from(), range.to(), pageQuery.page(), pageQuery.size());
        return toPageResult(repository.findByDateBetween(range.from(), range.to(), pageable(pageQuery)), pageQuery);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<Transaction> findByPeriodAndType(
            DateRange range, TransactionType type, PageQuery pageQuery) {
        log.debug("Querying transactions from={} to={} type={} page={} size={}",
                range.from(), range.to(), type, pageQuery.page(), pageQuery.size());
        return toPageResult(
                repository.findByDateBetweenAndType(range.from(), range.to(), type, pageable(pageQuery)), pageQuery);
    }

    private Pageable pageable(PageQuery pageQuery) {
        return PageRequest.of(pageQuery.page(), pageQuery.size(), ORDER);
    }

    private PageResult<Transaction> toPageResult(Page<TransactionEntity> page, PageQuery pageQuery) {
        return new PageResult<>(
                page.getContent().stream().map(mapper::toDomain).toList(),
                pageQuery.page(),
                pageQuery.size(),
                page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCategory(CategoryKey key) {
        return repository.existsByCategoryCodeAndType(key.code().value(), key.type());
    }

    @Override
    @Transactional
    public long deleteByCategory(CategoryKey key) {
        int deleted = repository.deleteByCategory(key.code().value(), key.type());
        log.info("Deleted {} transactions of category code={} type={}", deleted, key.code().value(), key.type());
        return deleted;
    }
}
