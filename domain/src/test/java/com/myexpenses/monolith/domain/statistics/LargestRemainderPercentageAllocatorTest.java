package com.myexpenses.monolith.domain.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class LargestRemainderPercentageAllocatorTest {

    private final LargestRemainderPercentageAllocator allocator = new LargestRemainderPercentageAllocator();

    private static List<Money> eur(String... values) {
        return java.util.Arrays.stream(values).map(v -> Money.eur(new BigDecimal(v))).toList();
    }

    private static BigDecimal sum(List<BigDecimal> l) {
        return l.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void threeEqualPartsSumExactly100AndTieGoesToLowestIndex() {
        List<BigDecimal> r = allocator.allocate(eur("10", "10", "10"));
        assertThat(r).containsExactly(new BigDecimal("33.4"), new BigDecimal("33.3"), new BigDecimal("33.3"));
        assertThat(sum(r)).isEqualByComparingTo("100.0");
    }

    @Test
    void oneThirdEachByAmounts() {
        List<BigDecimal> r = allocator.allocate(eur("1.00", "1.00", "1.00"));
        assertThat(sum(r)).isEqualByComparingTo("100.0");
    }

    @Test
    void equalRemaindersAreDeterministic() {
        List<Money> in = eur("1", "1", "1", "1", "1", "1", "1");
        List<BigDecimal> first = allocator.allocate(in);
        assertThat(allocator.allocate(in)).isEqualTo(first);
        assertThat(sum(first)).isEqualByComparingTo("100.0");
    }

    @Test
    void zeroTotalReturnsEmpty() {
        assertThat(allocator.allocate(eur("0", "0"))).isEmpty();
        assertThat(allocator.allocate(List.of())).isEmpty();
    }

    @Test
    void singleElementIs100() {
        assertThat(allocator.allocate(eur("42.42"))).containsExactly(new BigDecimal("100.0"));
    }

    @Test
    void configurableScale() {
        List<BigDecimal> r = new LargestRemainderPercentageAllocator(2).allocate(eur("10", "10", "10"));
        assertThat(r).containsExactly(new BigDecimal("33.34"), new BigDecimal("33.33"), new BigDecimal("33.33"));
        List<BigDecimal> z = new LargestRemainderPercentageAllocator(0).allocate(eur("10", "10", "10"));
        assertThat(sum(z)).isEqualByComparingTo("100");
        assertThat(z.getFirst().scale()).isZero();
    }

    @Test
    void negativeScaleRejected() {
        assertThatThrownBy(() -> new LargestRemainderPercentageAllocator(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void alwaysSums100ForManyUnevenAmounts() {
        List<BigDecimal> r = allocator.allocate(eur("0.01", "999.99", "13.37", "7.77", "123.45", "0.02"));
        assertThat(r).hasSize(6);
        assertThat(sum(r)).isEqualByComparingTo("100.0");
    }
}
