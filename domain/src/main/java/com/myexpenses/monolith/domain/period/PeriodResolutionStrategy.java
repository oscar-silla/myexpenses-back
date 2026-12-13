package com.myexpenses.monolith.domain.period;

import java.time.Clock;

public interface PeriodResolutionStrategy {

    boolean supports(PeriodQuery query);

    DateRange resolve(PeriodQuery query, Clock clock);
}
