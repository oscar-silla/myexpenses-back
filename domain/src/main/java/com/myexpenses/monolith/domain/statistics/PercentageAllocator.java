package com.myexpenses.monolith.domain.statistics;

import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.util.List;

/** Strategy to turn amounts into percentages that add up exactly to 100. */
public interface PercentageAllocator {

    /**
     * @return percentages aligned by position with the given amounts; empty list if the total is zero
     */
    List<BigDecimal> allocate(List<Money> amounts);
}
