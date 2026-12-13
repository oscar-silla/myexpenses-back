package com.myexpenses.monolith.domain.statistics;

import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

public record CategoryBreakdown(TransactionType type, Money total, List<CategoryShare> shares) {

    private static final Currency EUR = Currency.getInstance("EUR");

    public CategoryBreakdown {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(total, "total");
        shares = List.copyOf(shares);
    }

    public static CategoryBreakdown create(TransactionType type, List<CategoryTotal> totals,
            CategoryCatalog catalog, PercentageAllocator allocator) {
        List<Entry> entries = totals.stream()
                .filter(t -> t.amount().isPositive())
                .map(t -> new Entry(catalog.getRequired(new CategoryKey(t.code(), type)), t.amount()))
                .sorted(Comparator.<Entry, java.math.BigDecimal>comparing(e -> e.amount().amount()).reversed()
                        .thenComparingInt(e -> e.category().sortOrder()))
                .toList();
        Money total = entries.stream().map(Entry::amount).reduce(Money.zero(EUR), Money::add);
        List<java.math.BigDecimal> percentages = allocator.allocate(entries.stream().map(Entry::amount).toList());
        List<CategoryShare> shares = IntStream.range(0, percentages.size())
                .mapToObj(i -> new CategoryShare(entries.get(i).category(), entries.get(i).amount(), percentages.get(i)))
                .toList();
        return new CategoryBreakdown(type, total, shares);
    }

    private record Entry(com.myexpenses.monolith.domain.category.Category category, Money amount) {
    }
}
