package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.CategoryBreakdownQuery;
import com.myexpenses.monolith.application.in.model.CategoryBreakdownResult;
import com.myexpenses.monolith.application.in.port.GetCategoryBreakdownInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.statistics.CategoryBreakdown;
import com.myexpenses.monolith.domain.statistics.PercentageAllocator;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class GetCategoryBreakdownUseCase implements GetCategoryBreakdownInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final TransactionStatisticsPersistencePort statisticsPersistencePort;
    private final DateRangeFactory dateRangeFactory;
    private final PercentageAllocator percentageAllocator;

    public GetCategoryBreakdownUseCase(
            CategoryCatalogService categoryCatalogService,
            TransactionStatisticsPersistencePort statisticsPersistencePort,
            DateRangeFactory dateRangeFactory,
            PercentageAllocator percentageAllocator) {
        this.categoryCatalogService = categoryCatalogService;
        this.statisticsPersistencePort = statisticsPersistencePort;
        this.dateRangeFactory = dateRangeFactory;
        this.percentageAllocator = percentageAllocator;
    }

    @Override
    public CategoryBreakdownResult getBreakdown(CategoryBreakdownQuery query) {
        DateRange range = dateRangeFactory.create(query.period());
        log.info("Computing category breakdown from={} to={} type={}", range.from(), range.to(), query.type());
        CategoryCatalog catalog = categoryCatalogService.loadCatalog();
        List<TransactionType> types = query.type() == null
                ? List.of(TransactionType.values())
                : List.of(query.type());
        List<CategoryBreakdown> breakdowns = types.stream()
                .map(type -> CategoryBreakdown.create(
                        type, statisticsPersistencePort.sumByCategory(range, type), catalog, percentageAllocator))
                .toList();
        log.info("Category breakdown computed from={} to={} breakdowns={}",
                range.from(), range.to(), breakdowns.size());
        return new CategoryBreakdownResult(range, breakdowns);
    }
}
