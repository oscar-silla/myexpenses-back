package com.myexpenses.monolith.infrastructure.persistence;

import static com.myexpenses.monolith.infrastructure.persistence.TestTx.BASE;
import static com.myexpenses.monolith.infrastructure.persistence.TestTx.tx;
import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.adapter.JpaCategoryQueryPersistenceAdapter;
import com.myexpenses.monolith.infrastructure.persistence.adapter.JpaTransactionPersistenceAdapter;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryActivityMapperImpl;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import({JpaCategoryQueryPersistenceAdapter.class, JpaTransactionPersistenceAdapter.class, CategoryActivityMapperImpl.class,
        TransactionEntityMapper.class})
class JpaCategoryQueryPersistenceAdapterTest extends AbstractPostgresIT {

    private static final DateRange DECEMBER = new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
    private static final LocalDate D15 = LocalDate.of(2026, 12, 15);

    @Autowired
    JpaCategoryQueryPersistenceAdapter adapter;
    @Autowired
    JpaTransactionPersistenceAdapter txAdapter;
    @Autowired
    EntityManager em;
    @Autowired
    EntityManagerFactory emf;

    private void save(TransactionType type, String amount, String category, LocalDate date) {
        txAdapter.save(tx(UUID.randomUUID(), type, amount, category, "t", date, BASE));
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private CategoryActivity find(List<CategoryActivity> all, String code, TransactionType type) {
        return all.stream()
                .filter(a -> a.category().key().code().value().equals(code) && a.category().key().type() == type)
                .findFirst().orElseThrow();
    }

    @Test
    void categoriesWithoutTransactionsAppearWithZeroCountAndZeroTotal() {
        List<CategoryActivity> all = adapter.findWithActivity(DECEMBER, null);

        assertThat(all).hasSize(8);
        assertThat(all).allSatisfy(a -> {
            assertThat(a.transactionCount()).isZero();
            assertThat(a.total().amount()).isEqualByComparingTo("0.00");
        });
    }

    @Test
    void countAndSumAreCorrectPerCategory() {
        save(TransactionType.EXPENSE, "800.00", "HOUSING", LocalDate.of(2026, 12, 1));
        save(TransactionType.EXPENSE, "50.25", "HOUSING", D15);
        save(TransactionType.EXPENSE, "10.10", "GROCERIES", D15);
        save(TransactionType.INCOME, "2650.00", "SALARY", D15);
        flushAndClear();

        List<CategoryActivity> all = adapter.findWithActivity(DECEMBER, null);

        CategoryActivity housing = find(all, "HOUSING", TransactionType.EXPENSE);
        assertThat(housing.transactionCount()).isEqualTo(2);
        assertThat(housing.total().amount()).isEqualByComparingTo("850.25");
        CategoryActivity groceries = find(all, "GROCERIES", TransactionType.EXPENSE);
        assertThat(groceries.transactionCount()).isEqualTo(1);
        assertThat(groceries.total().amount()).isEqualByComparingTo("10.10");
        assertThat(find(all, "SALARY", TransactionType.INCOME).total().amount()).isEqualByComparingTo("2650.00");
        assertThat(find(all, "LEISURE", TransactionType.EXPENSE).transactionCount()).isZero();
        assertThat(all).hasSize(8);
    }

    @Test
    void periodBoundsAreInclusiveAndOutsideTransactionsDoNotCount() {
        save(TransactionType.EXPENSE, "1.00", "HOUSING", LocalDate.of(2026, 11, 30));
        save(TransactionType.EXPENSE, "2.00", "HOUSING", LocalDate.of(2026, 12, 1));
        save(TransactionType.EXPENSE, "3.00", "HOUSING", LocalDate.of(2026, 12, 31));
        save(TransactionType.EXPENSE, "4.00", "HOUSING", LocalDate.of(2027, 1, 1));
        flushAndClear();

        CategoryActivity housing = find(adapter.findWithActivity(DECEMBER, null),
                "HOUSING", TransactionType.EXPENSE);

        assertThat(housing.transactionCount()).isEqualTo(2);
        assertThat(housing.total().amount()).isEqualByComparingTo("5.00");
    }

    @Test
    void transactionsOnlyOutsidePeriodKeepCategoryWithZeros() {
        save(TransactionType.EXPENSE, "99.00", "HOUSING", LocalDate.of(2026, 10, 10));
        flushAndClear();

        List<CategoryActivity> all = adapter.findWithActivity(DECEMBER, null);

        CategoryActivity housing = find(all, "HOUSING", TransactionType.EXPENSE);
        assertThat(housing.transactionCount()).isZero();
        assertThat(housing.total().amount()).isEqualByComparingTo("0.00");
        assertThat(all).hasSize(8);
    }

    @Test
    void typeFilterRestrictsResultsAndNoFilterReturnsBoth() {
        save(TransactionType.EXPENSE, "10.00", "HOUSING", D15);
        save(TransactionType.INCOME, "20.00", "SALARY", D15);
        flushAndClear();

        List<CategoryActivity> incomes = adapter.findWithActivity(DECEMBER, TransactionType.INCOME);
        List<CategoryActivity> expenses = adapter.findWithActivity(DECEMBER, TransactionType.EXPENSE);
        List<CategoryActivity> both = adapter.findWithActivity(DECEMBER, null);

        assertThat(incomes).hasSize(3).allMatch(a -> a.category().key().type() == TransactionType.INCOME);
        assertThat(expenses).hasSize(5).allMatch(a -> a.category().key().type() == TransactionType.EXPENSE);
        assertThat(both).hasSize(8);
    }

    @Test
    void categoryMetadataIsMapped() {
        CategoryActivity salary = find(adapter.findWithActivity(DECEMBER, null),
                "SALARY", TransactionType.INCOME);
        assertThat(salary.category().name()).isEqualTo("Nómina");
        assertThat(salary.category().color().value()).isEqualTo("#22553B");
        assertThat(salary.category().sortOrder()).isEqualTo(1);
    }

    @Test
    void listingExecutesASingleSqlStatement() {
        save(TransactionType.EXPENSE, "10.00", "HOUSING", D15);
        save(TransactionType.INCOME, "20.00", "SALARY", D15);
        flushAndClear();
        Statistics stats = emf.unwrap(SessionFactory.class).getStatistics();
        stats.setStatisticsEnabled(true);
        stats.clear();

        List<CategoryActivity> all = adapter.findWithActivity(DECEMBER, null);

        assertThat(all).hasSize(8);
        assertThat(stats.getPrepareStatementCount()).isEqualTo(1);
    }
}
