package com.myexpenses.monolith.infrastructure.persistence;

import static com.myexpenses.monolith.infrastructure.persistence.TestTx.expense;
import static com.myexpenses.monolith.infrastructure.persistence.TestTx.income;
import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.statistics.CategoryTotal;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.adapter.JpaTransactionPersistenceAdapter;
import com.myexpenses.monolith.infrastructure.persistence.adapter.JpaTransactionStatisticsPersistenceAdapter;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

@Import({JpaTransactionStatisticsPersistenceAdapter.class, JpaTransactionPersistenceAdapter.class,
        TransactionEntityMapper.class})
class JpaTransactionStatisticsPersistenceAdapterTest extends AbstractPostgresIT {

    private static final DateRange DECEMBER = new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

    @Autowired
    JpaTransactionStatisticsPersistenceAdapter stats;
    @Autowired
    JpaTransactionPersistenceAdapter persistence;

    private static LocalDate dec(int day) {
        return LocalDate.of(2026, 12, day);
    }

    private void save(Transaction... txs) {
        for (Transaction t : txs) {
            persistence.save(t);
        }
    }

    private void seedDesignData() {
        save(income("2650.00", "SALARY", dec(1)),
                income("620.00", "FREELANCE", dec(10)),
                income("150.00", "INVESTMENTS", dec(15)),
                expense("850.00", "HOUSING", dec(2)),
                expense("142.30", "GROCERIES", dec(5)),
                expense("200.00", "GROCERIES", dec(20)),
                expense("230.00", "LEISURE", dec(12)),
                expense("128.50", "UTILITIES", dec(8)),
                expense("95.00", "TRANSPORT", dec(18)));
    }

    private Map<String, Money> byCode(List<CategoryTotal> totals) {
        return totals.stream().collect(Collectors.toMap(c -> c.code().value(), CategoryTotal::amount));
    }

    @Test
    void sumByTypeMatchesDesignData() {
        seedDesignData();
        Map<TransactionType, Money> sums = stats.sumByType(DECEMBER);
        assertThat(sums).containsOnlyKeys(TransactionType.INCOME, TransactionType.EXPENSE);
        assertThat(sums.get(TransactionType.INCOME)).isEqualTo(Money.eur(new BigDecimal("3420.00")));
        assertThat(sums.get(TransactionType.EXPENSE)).isEqualTo(Money.eur(new BigDecimal("1645.80")));
        assertThat(sums.get(TransactionType.EXPENSE).amount().scale()).isEqualTo(2);
        assertThat(sums.get(TransactionType.EXPENSE).currency().getCurrencyCode()).isEqualTo("EUR");
    }

    @Test
    void sumByCategoryExpenseMatchesDesignData() {
        seedDesignData();
        List<CategoryTotal> totals = stats.sumByCategory(DECEMBER, TransactionType.EXPENSE);
        assertThat(totals).hasSize(5);
        Map<String, Money> m = byCode(totals);
        assertThat(m.get("HOUSING")).isEqualTo(Money.eur(new BigDecimal("850.00")));
        assertThat(m.get("GROCERIES")).isEqualTo(Money.eur(new BigDecimal("342.30")));
        assertThat(m.get("LEISURE")).isEqualTo(Money.eur(new BigDecimal("230.00")));
        assertThat(m.get("UTILITIES")).isEqualTo(Money.eur(new BigDecimal("128.50")));
        assertThat(m.get("TRANSPORT")).isEqualTo(Money.eur(new BigDecimal("95.00")));
    }

    @Test
    void sumByCategoryIncomeIsIsolatedFromExpenses() {
        seedDesignData();
        Map<String, Money> m = byCode(stats.sumByCategory(DECEMBER, TransactionType.INCOME));
        assertThat(m).containsOnlyKeys("SALARY", "FREELANCE", "INVESTMENTS");
        assertThat(m.get("SALARY")).isEqualTo(Money.eur(new BigDecimal("2650.00")));
        assertThat(m.get("FREELANCE")).isEqualTo(Money.eur(new BigDecimal("620.00")));
        assertThat(m.get("INVESTMENTS")).isEqualTo(Money.eur(new BigDecimal("150.00")));
    }

    @Test
    void rangeWithoutDataIsEmpty() {
        seedDesignData();
        DateRange january = new DateRange(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));
        assertThat(stats.sumByType(january)).isEmpty();
        assertThat(stats.sumByCategory(january, TransactionType.EXPENSE)).isEmpty();
        assertThat(stats.sumByCategory(january, TransactionType.INCOME)).isEmpty();
    }

    @Test
    void emptyDatabaseIsEmpty() {
        assertThat(stats.sumByType(DECEMBER)).isEmpty();
        assertThat(stats.sumByCategory(DECEMBER, TransactionType.EXPENSE)).isEmpty();
    }

    @Test
    void onlyOneTypePresentYieldsOnlyThatKey() {
        save(expense("10.00", "HOUSING", dec(3)));
        assertThat(stats.sumByType(DECEMBER)).containsOnlyKeys(TransactionType.EXPENSE);
    }

    @Test
    void sumsOnlyWithinInclusiveRange() {
        save(expense("1.00", "HOUSING", LocalDate.of(2026, 11, 30)),
                expense("2.00", "HOUSING", dec(1)),
                expense("4.00", "HOUSING", dec(31)),
                expense("8.00", "HOUSING", LocalDate.of(2027, 1, 1)));
        assertThat(stats.sumByType(DECEMBER).get(TransactionType.EXPENSE))
                .isEqualTo(Money.eur(new BigDecimal("6.00")));
        assertThat(byCode(stats.sumByCategory(DECEMBER, TransactionType.EXPENSE)).get("HOUSING"))
                .isEqualTo(Money.eur(new BigDecimal("6.00")));
        DateRange singleDay = new DateRange(dec(31), dec(31));
        assertThat(stats.sumByType(singleDay).get(TransactionType.EXPENSE))
                .isEqualTo(Money.eur(new BigDecimal("4.00")));
    }

    @Test
    void decimalSumsAreExact() {
        save(expense("0.10", "HOUSING", dec(3)), expense("0.20", "HOUSING", dec(4)));
        Money total = stats.sumByType(DECEMBER).get(TransactionType.EXPENSE);
        assertThat(total).isEqualTo(Money.eur(new BigDecimal("0.30")));
        assertThat(total.amount().toPlainString()).isEqualTo("0.30");
        assertThat(byCode(stats.sumByCategory(DECEMBER, TransactionType.EXPENSE)).get("HOUSING").amount().toPlainString())
                .isEqualTo("0.30");
    }

    @Test
    void totalsReflectEditionAndDeletionOfATransaction() {
        Transaction groceries = expense("100.00", "GROCERIES", dec(5));
        Transaction leisure = expense("40.00", "LEISURE", dec(6));
        save(groceries, leisure);

        persistence.update(new Transaction(groceries.id(), TransactionType.INCOME,
                Money.eur(new BigDecimal("70.00")), new com.myexpenses.monolith.domain.category.CategoryCode("SALARY"),
                groceries.description(), dec(7), groceries.createdAt()));

        assertThat(stats.sumByType(DECEMBER))
                .containsEntry(TransactionType.INCOME, Money.eur(new BigDecimal("70.00")))
                .containsEntry(TransactionType.EXPENSE, Money.eur(new BigDecimal("40.00")));
        assertThat(byCode(stats.sumByCategory(DECEMBER, TransactionType.EXPENSE))).containsOnlyKeys("LEISURE");

        persistence.delete(leisure.id());

        assertThat(stats.sumByType(DECEMBER)).containsOnlyKeys(TransactionType.INCOME);
        assertThat(stats.sumByCategory(DECEMBER, TransactionType.EXPENSE)).isEmpty();
    }
}
