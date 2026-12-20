package com.myexpenses.monolith.infrastructure.persistence.mapper;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryFactory;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.infrastructure.persistence.repository.CategoryActivityRow;
import java.math.BigDecimal;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper(componentModel = "spring")
public interface CategoryActivityMapper {

    @Mapping(target = "category", source = "row", qualifiedByName = "toCategory")
    @Mapping(target = "transactionCount", source = "row.transactionCount")
    @Mapping(target = "total", source = "row.total", qualifiedByName = "toMoney")
    CategoryActivity toDomain(CategoryActivityRow row);

    @Named("toCategory")
    default Category toCategory(CategoryActivityRow row) {
        return CategoryFactory.restore(
                new CategoryKey(new CategoryCode(row.code()), row.type()),
                row.name(),
                new HexColor(row.color().trim()),
                row.sortOrder());
    }

    @Named("toMoney")
    default Money toMoney(BigDecimal total) {
        return Money.eur(total);
    }
}
