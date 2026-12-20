package com.myexpenses.monolith.infrastructure.persistence.adapter;

import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryEntity;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryJpaId;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryEntityMapper;
import com.myexpenses.monolith.infrastructure.persistence.repository.CategoryJpaRepository;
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
public class JpaCategoryPersistenceAdapter implements CategoryPersistencePort {

    private final CategoryJpaRepository repository;
    private final CategoryEntityMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public List<Category> findAll() {
        List<Category> categories = repository.findAll().stream().map(mapper::toDomain).toList();
        log.debug("Loaded {} categories", categories.size());
        return categories;
    }

    @Override
    @Transactional
    public Category save(Category category) {
        log.debug("Persisting category code={} type={}", category.key().code().value(), category.key().type());
        Category saved = mapper.toDomain(repository.save(mapper.toEntity(category)));
        log.info("Category persisted code={} type={}", saved.key().code().value(), saved.key().type());
        return saved;
    }

    @Override
    @Transactional
    public Category update(Category category) {
        CategoryJpaId id = toId(category.key());
        CategoryEntity entity = repository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Category not found: " + id));
        entity.setName(category.name());
        entity.setColor(category.color().value());
        log.info("Category updated code={} type={}", id.code(), id.type());
        return mapper.toDomain(entity);
    }

    @Override
    @Transactional
    public void delete(CategoryKey key) {
        CategoryJpaId id = toId(key);
        repository.deleteById(id);
        log.info("Category deleted code={} type={}", id.code(), id.type());
    }

    private CategoryJpaId toId(CategoryKey key) {
        return new CategoryJpaId(key.code().value(), key.type());
    }
}
