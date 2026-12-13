package com.myexpenses.monolith.infrastructure.persistence.adapter;

import com.myexpenses.monolith.application.out.port.CategoryPersistencePort;
import com.myexpenses.monolith.domain.category.Category;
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
}
