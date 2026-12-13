package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.application.common.stereotype.UseCase;
import com.myexpenses.monolith.application.in.port.GetPeriodSummaryInputPort;
import com.myexpenses.monolith.application.out.port.TransactionStatisticsPersistencePort;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.DateRangeFactory;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.statistics.PeriodSummary;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@UseCase
public class GetPeriodSummaryUseCase implements GetPeriodSummaryInputPort {

    private final TransactionStatisticsPersistencePort statisticsPersistencePort;
    private final DateRangeFactory dateRangeFactory;

    public GetPeriodSummaryUseCase(
            TransactionStatisticsPersistencePort statisticsPersistencePort, DateRangeFactory dateRangeFactory) {
        this.statisticsPersistencePort = statisticsPersistencePort;
        this.dateRangeFactory = dateRangeFactory;
    }

    @Override
    public PeriodSummary getSummary(PeriodQuery period) {
        DateRange range = dateRangeFactory.create(period);
        log.info("Computing period summary from={} to={}", range.from(), range.to());
        PeriodSummary summary = PeriodSummary.create(range, statisticsPersistencePort.sumByType(range));
        log.info("Period summary computed from={} to={}", range.from(), range.to());
        return summary;
    }
}
