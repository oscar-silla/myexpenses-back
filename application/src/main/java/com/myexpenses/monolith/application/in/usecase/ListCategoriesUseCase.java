package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.ListCategoriesQuery;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.out.port.CategoryQueryPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class ListCategoriesUseCase implements ListCategoriesInputPort {

    private static final Comparator<CategoryActivity> ORDER = Comparator
            .comparingInt((CategoryActivity a) -> a.category().key().type().ordinal())
            .thenComparingInt(a -> a.category().sortOrder());

    private final CategoryQueryPersistencePort categoryQueryPersistencePort;
    private final DateRangeFactory dateRangeFactory;

    public ListCategoriesUseCase(
            CategoryQueryPersistencePort categoryQueryPersistencePort, DateRangeFactory dateRangeFactory) {
        this.categoryQueryPersistencePort = categoryQueryPersistencePort;
        this.dateRangeFactory = dateRangeFactory;
    }

    @Override
    public List<CategoryActivity> listCategories(ListCategoriesQuery query) {
        DateRange range = dateRangeFactory.create(query.period());
        log.info("Listing categories from={} to={} type={}", range.from(), range.to(), query.type());
        List<CategoryActivity> result = categoryQueryPersistencePort.findWithActivity(range, query.type()).stream()
                .sorted(ORDER)
                .toList();
        log.info("Categories listed from={} to={} returned={}", range.from(), range.to(), result.size());
        return result;
    }
}
