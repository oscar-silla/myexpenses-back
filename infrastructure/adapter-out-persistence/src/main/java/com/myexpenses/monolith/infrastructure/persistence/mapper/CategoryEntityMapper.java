package com.myexpenses.monolith.infrastructure.persistence.mapper;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryFactory;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryEntity;
import org.springframework.stereotype.Component;

@Component
public class CategoryEntityMapper {

    public Category toDomain(CategoryEntity e) {
        return CategoryFactory.restore(
                new CategoryKey(new CategoryCode(e.getId().code()), e.getId().type()),
                e.getName(),
                new HexColor(e.getColor().trim()),
                e.getSortOrder());
    }
}
