package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.model.ListTransactionsQuery;
import com.myexpenses.monolith.application.in.model.TransactionPage;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.application.in.service.CategoryCatalogService;
import com.myexpenses.monolith.application.out.port.TransactionPersistencePort;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.transaction.Transaction;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class ListTransactionsUseCase implements ListTransactionsInputPort {

    private final CategoryCatalogService categoryCatalogService;
    private final TransactionPersistencePort transactionPersistencePort;
    private final DateRangeFactory dateRangeFactory;

    public ListTransactionsUseCase(
            CategoryCatalogService categoryCatalogService,
            TransactionPersistencePort transactionPersistencePort,
            DateRangeFactory dateRangeFactory) {
        this.categoryCatalogService = categoryCatalogService;
        this.transactionPersistencePort = transactionPersistencePort;
        this.dateRangeFactory = dateRangeFactory;
    }

    @Override
    public TransactionPage list(ListTransactionsQuery query) {
        DateRange range = dateRangeFactory.create(query.period());
        log.info("Listing transactions from={} to={} type={} page={} size={}",
                range.from(), range.to(), query.type(), query.pageQuery().page(), query.pageQuery().size());
        PageResult<Transaction> result = query.type()
                .map(type -> transactionPersistencePort.findByPeriodAndType(range, type, query.pageQuery()))
                .orElseGet(() -> transactionPersistencePort.findByPeriod(range, query.pageQuery()));
        CategoryCatalog catalog = categoryCatalogService.loadCatalog();
        PageResult<TransactionView> views =
                result.map(tx -> new TransactionView(tx, catalog.getRequired(tx.categoryKey())));
        log.info("Transactions listed from={} to={} returned={} total={}",
                range.from(), range.to(), views.items().size(), views.totalElements());
        return new TransactionPage(range, views);
    }
}
