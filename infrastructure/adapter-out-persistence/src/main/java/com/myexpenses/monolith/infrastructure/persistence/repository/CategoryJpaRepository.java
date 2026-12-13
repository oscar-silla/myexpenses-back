package com.myexpenses.monolith.infrastructure.persistence.repository;

import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryEntity;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryJpaId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryJpaRepository extends JpaRepository<CategoryEntity, CategoryJpaId> {
}
