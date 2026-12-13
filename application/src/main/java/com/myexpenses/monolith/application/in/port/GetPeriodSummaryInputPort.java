package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.statistics.PeriodSummary;

public interface GetPeriodSummaryInputPort {

    PeriodSummary getSummary(PeriodQuery period);
}
