package com.myexpenses.monolith.domain.statistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class CategoryBreakdownTest {

    private static final LargestRemainderPercentageAllocator ALLOCATOR = new LargestRemainderPercentageAllocator();

    private static Category cat(String code, TransactionType type, int order) {
        return new Category(new CategoryKey(new CategoryCode(code), type), code, new HexColor("#AABBCC"), order);
    }

    private static Money m(String v) {
        return Money.eur(new BigDecimal(v));
    }

    private static CategoryTotal t(String code, String amount) {
        return new CategoryTotal(new CategoryCode(code), m(amount));
    }

    private static final CategoryCatalog CATALOG = new CategoryCatalog(List.of(
            cat("NOMINA", TransactionType.INCOME, 1),
            cat("FREELANCE", TransactionType.INCOME, 2),
            cat("INVERSIONES", TransactionType.INCOME, 3),
            cat("VIVIENDA", TransactionType.EXPENSE, 1),
            cat("ALIMENTACION", TransactionType.EXPENSE, 2),
            cat("OCIO", TransactionType.EXPENSE, 3),
            cat("SUMINISTROS", TransactionType.EXPENSE, 4),
            cat("TRANSPORTE", TransactionType.EXPENSE, 5)));

    private static BigDecimal sumPct(CategoryBreakdown b) {
        return b.shares().stream().map(CategoryShare::percentage).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void filtersZeroAmountsAndSortsByAmountDescThenSortOrder() {
        CategoryBreakdown b = CategoryBreakdown.create(TransactionType.EXPENSE,
                List.of(t("OCIO", "50"), t("VIVIENDA", "0"), t("TRANSPORTE", "100"), t("ALIMENTACION", "50")),
                CATALOG, ALLOCATOR);
        assertThat(b.shares()).extracting(s -> s.category().key().code().value())
                .containsExactly("TRANSPORTE", "ALIMENTACION", "OCIO");
        assertThat(b.total()).isEqualTo(m("200"));
        assertThat(b.type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(sumPct(b)).isEqualByComparingTo("100.0");
    }

    @Test
    void unknownCategoryThrows() {
        assertThatThrownBy(() -> CategoryBreakdown.create(TransactionType.EXPENSE, List.of(t("NOMINA", "10")),
                CATALOG, ALLOCATOR)).isInstanceOf(CategoryNotFoundException.class);
        assertThatThrownBy(() -> CategoryBreakdown.create(TransactionType.EXPENSE, List.of(t("XXX", "10")),
                CATALOG, ALLOCATOR)).isInstanceOf(CategoryNotFoundException.class);
    }

    @Test
    void emptyGivesZeroTotalAndNoShares() {
        CategoryBreakdown b = CategoryBreakdown.create(TransactionType.INCOME, List.of(), CATALOG, ALLOCATOR);
        assertThat(b.total()).isEqualTo(m("0.00"));
        assertThat(b.shares()).isEmpty();
    }

    @Test
    void onlyZeroAmountsGivesEmpty() {
        CategoryBreakdown b = CategoryBreakdown.create(TransactionType.EXPENSE, List.of(t("OCIO", "0")), CATALOG, ALLOCATOR);
        assertThat(b.total()).isEqualTo(m("0.00"));
        assertThat(b.shares()).isEmpty();
    }

    @Test
    void designDataset() {
        CategoryBreakdown income = CategoryBreakdown.create(TransactionType.INCOME,
                List.of(t("INVERSIONES", "150"), t("NOMINA", "2650"), t("FREELANCE", "620")), CATALOG, ALLOCATOR);
        CategoryBreakdown expense = CategoryBreakdown.create(TransactionType.EXPENSE,
                List.of(t("TRANSPORTE", "95"), t("VIVIENDA", "850"), t("OCIO", "230"),
                        t("SUMINISTROS", "128.50"), t("ALIMENTACION", "342.30")), CATALOG, ALLOCATOR);

        assertThat(income.total()).isEqualTo(m("3420.00"));
        assertThat(expense.total()).isEqualTo(m("1645.80"));
        assertThat(income.shares()).extracting(s -> s.category().key().code().value())
                .containsExactly("NOMINA", "FREELANCE", "INVERSIONES");
        assertThat(expense.shares()).extracting(s -> s.category().key().code().value())
                .containsExactly("VIVIENDA", "ALIMENTACION", "OCIO", "SUMINISTROS", "TRANSPORTE");
        assertThat(sumPct(income)).isEqualByComparingTo("100.0");
        assertThat(sumPct(expense)).isEqualByComparingTo("100.0");

        PeriodSummary s = PeriodSummary.create(
                new com.myexpenses.monolith.domain.period.DateRange(
                        java.time.LocalDate.of(2026, 3, 1), java.time.LocalDate.of(2026, 3, 31)),
                java.util.Map.of(TransactionType.INCOME, income.total(), TransactionType.EXPENSE, expense.total()));
        assertThat(s.balance()).isEqualTo(m("1774.20"));
    }
}
