package com.myexpenses.monolith.domain.statistics;

import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Largest remainder method; ties are resolved by lowest index. */
public final class LargestRemainderPercentageAllocator implements PercentageAllocator {

    private static final int WORKING_SCALE = 10;

    private final int scale;

    public LargestRemainderPercentageAllocator() {
        this(1);
    }

    public LargestRemainderPercentageAllocator(int scale) {
        if (scale < 0) {
            throw new IllegalArgumentException("Scale must not be negative");
        }
        this.scale = scale;
    }

    @Override
    public List<BigDecimal> allocate(List<Money> amounts) {
        BigDecimal total = amounts.stream().map(Money::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() <= 0) {
            return Collections.emptyList();
        }
        BigDecimal units = BigDecimal.valueOf(100).movePointRight(scale);
        int size = amounts.size();
        long[] base = new long[size];
        BigDecimal[] remainder = new BigDecimal[size];
        long assigned = 0;
        for (int i = 0; i < size; i++) {
            BigDecimal exact = amounts.get(i).amount().multiply(units)
                    .divide(total, WORKING_SCALE, RoundingMode.DOWN);
            BigDecimal floor = exact.setScale(0, RoundingMode.DOWN);
            base[i] = floor.longValueExact();
            remainder[i] = exact.subtract(floor);
            assigned += base[i];
        }
        long missing = units.longValueExact() - assigned;
        IntStream.range(0, size).boxed()
                .sorted(Comparator.<Integer, BigDecimal>comparing(i -> remainder[i]).reversed()
                        .thenComparing(Comparator.naturalOrder()))
                .limit(missing)
                .forEach(i -> base[i]++);
        List<BigDecimal> result = new ArrayList<>(size);
        for (long value : base) {
            result.add(BigDecimal.valueOf(value, scale));
        }
        return List.copyOf(result);
    }
}
