package com.myexpenses.monolith.infrastructure.persistence;

import static com.myexpenses.monolith.infrastructure.persistence.TestTx.BASE;
import static com.myexpenses.monolith.infrastructure.persistence.TestTx.tx;
import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.adapter.JpaTransactionPersistenceAdapter;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Import({JpaTransactionPersistenceAdapter.class, TransactionEntityMapper.class})
class JpaTransactionPersistenceAdapterTest extends AbstractPostgresIT {

    private static final DateRange DECEMBER = new DateRange(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
    private static final LocalDate D15 = LocalDate.of(2026, 12, 15);

    @Autowired
    JpaTransactionPersistenceAdapter adapter;
    @Autowired
    EntityManager em;
    @Autowired
    JdbcTemplate jdbc;

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private List<UUID> ids(PageResult<Transaction> page) {
        return page.items().stream().map(t -> t.id().value()).toList();
    }

    @Test
    void roundTripPreservesAllFields() {
        UUID id = UUID.randomUUID();
        Transaction original = tx(id, TransactionType.INCOME, "2650.00", "SALARY", "Nómina diciembre", D15,
                BASE.plusMillis(123));
        Transaction saved = adapter.save(original);
        assertThat(saved).isEqualTo(original);
        flushAndClear();

        PageResult<Transaction> page = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(0, 10));
        assertThat(page.items()).hasSize(1);
        Transaction loaded = page.items().get(0);
        assertThat(loaded.id().value()).isEqualTo(id);
        assertThat(loaded.type()).isEqualTo(TransactionType.INCOME);
        assertThat(loaded.amount().amount()).isEqualByComparingTo("2650.00");
        assertThat(loaded.amount().amount().scale()).isEqualTo(2);
        assertThat(loaded.amount().currency().getCurrencyCode()).isEqualTo("EUR");
        assertThat(loaded.categoryCode().value()).isEqualTo("SALARY");
        assertThat(loaded.description().value()).isEqualTo("Nómina diciembre");
        assertThat(loaded.date()).isEqualTo(D15);
        assertThat(loaded.createdAt()).isEqualTo(original.createdAt());
        assertThat(loaded).isEqualTo(original);
    }

    @Test
    void saveStoresColumnsAsExpectedInDatabase() {
        UUID id = UUID.randomUUID();
        adapter.save(tx(id, TransactionType.EXPENSE, "12.5", "GROCERIES", "Pan", D15, BASE));
        flushAndClear();
        assertThat(jdbc.queryForObject("SELECT amount FROM transactions WHERE id = ?", java.math.BigDecimal.class, id))
                .isEqualByComparingTo("12.50");
        assertThat(jdbc.queryForObject("SELECT currency FROM transactions WHERE id = ?", String.class, id)).isEqualTo("EUR");
        assertThat(jdbc.queryForObject("SELECT type FROM transactions WHERE id = ?", String.class, id)).isEqualTo("EXPENSE");
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void saveWithIncoherentCategoryAndTypeViolatesCompositeForeignKey() {
        Transaction bad = tx(UUID.randomUUID(), TransactionType.EXPENSE, "10.00", "SALARY", "incoherente", D15, BASE);
        Throwable thrown = org.assertj.core.api.Assertions.catchThrowable(() -> adapter.save(bad));
        assertThat(thrown).isNotNull();
        System.out.println("FK violation exception: " + thrown.getClass().getName());
        assertThat(thrown).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        assertThat(rootMessage(thrown)).contains("fk_transactions_category");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions", Integer.class)).isZero();
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage();
    }

    @Test
    void rangeIsInclusiveOnBothEndsAndExcludesOutside() {
        UUID dayBefore = UUID.randomUUID();
        UUID first = UUID.randomUUID();
        UUID last = UUID.randomUUID();
        UUID dayAfter = UUID.randomUUID();
        adapter.save(tx(dayBefore, TransactionType.EXPENSE, "1.00", "HOUSING", "antes", LocalDate.of(2026, 11, 30), BASE));
        adapter.save(tx(first, TransactionType.EXPENSE, "2.00", "HOUSING", "uno", LocalDate.of(2026, 12, 1), BASE));
        adapter.save(tx(last, TransactionType.EXPENSE, "3.00", "HOUSING", "treinta y uno", LocalDate.of(2026, 12, 31), BASE));
        adapter.save(tx(dayAfter, TransactionType.EXPENSE, "4.00", "HOUSING", "despues", LocalDate.of(2027, 1, 1), BASE));
        flushAndClear();

        PageResult<Transaction> page = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(0, 10));
        assertThat(ids(page)).containsExactly(last, first);
        assertThat(page.totalElements()).isEqualTo(2);
    }

    @Test
    void typeFilterIsOptional() {
        adapter.save(tx(UUID.randomUUID(), TransactionType.INCOME, "100.00", "SALARY", "i", D15, BASE));
        adapter.save(tx(UUID.randomUUID(), TransactionType.EXPENSE, "10.00", "HOUSING", "e1", D15, BASE));
        adapter.save(tx(UUID.randomUUID(), TransactionType.EXPENSE, "20.00", "LEISURE", "e2", D15, BASE));
        flushAndClear();

        PageQuery q = new PageQuery(0, 10);
        assertThat(adapter.findByPeriod(DECEMBER, Optional.empty(), q).totalElements()).isEqualTo(3);
        PageResult<Transaction> incomes = adapter.findByPeriod(DECEMBER, Optional.of(TransactionType.INCOME), q);
        assertThat(incomes.items()).hasSize(1).allMatch(t -> t.type() == TransactionType.INCOME);
        PageResult<Transaction> expenses = adapter.findByPeriod(DECEMBER, Optional.of(TransactionType.EXPENSE), q);
        assertThat(expenses.items()).hasSize(2).allMatch(t -> t.type() == TransactionType.EXPENSE);
        assertThat(expenses.totalElements()).isEqualTo(2);
    }

    @Test
    void ordersByDateDescThenCreatedAtDescThenIdDesc() {
        UUID oldDay = UUID.fromString("00000000-0000-0000-0000-0000000000ff");
        UUID newDayEarly = UUID.fromString("00000000-0000-0000-0000-0000000000f0");
        UUID newDayLate = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID tieLowId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID tieHighId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        LocalDate newer = LocalDate.of(2026, 12, 20);
        adapter.save(tx(oldDay, TransactionType.EXPENSE, "1.00", "HOUSING", "viejo", D15, BASE.plusSeconds(500)));
        adapter.save(tx(newDayEarly, TransactionType.EXPENSE, "1.00", "HOUSING", "temprano", newer, BASE));
        adapter.save(tx(newDayLate, TransactionType.EXPENSE, "1.00", "HOUSING", "tarde", newer, BASE.plusSeconds(60)));
        adapter.save(tx(tieLowId, TransactionType.EXPENSE, "1.00", "HOUSING", "empate1", newer, BASE.plusSeconds(120)));
        adapter.save(tx(tieHighId, TransactionType.EXPENSE, "1.00", "HOUSING", "empate2", newer, BASE.plusSeconds(120)));
        flushAndClear();

        PageResult<Transaction> page = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(0, 10));
        assertThat(ids(page)).containsExactly(tieHighId, tieLowId, newDayLate, newDayEarly, oldDay);
    }

    @Test
    void paginatesWithTotals() {
        for (int i = 1; i <= 5; i++) {
            adapter.save(tx(UUID.randomUUID(), TransactionType.EXPENSE, "1.00", "HOUSING", "t" + i,
                    LocalDate.of(2026, 12, i), BASE));
        }
        flushAndClear();

        PageResult<Transaction> p0 = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(0, 2));
        assertThat(p0.items()).extracting(t -> t.description().value()).containsExactly("t5", "t4");
        assertThat(p0.page()).isZero();
        assertThat(p0.size()).isEqualTo(2);
        assertThat(p0.totalElements()).isEqualTo(5);
        assertThat(p0.totalPages()).isEqualTo(3);

        PageResult<Transaction> p1 = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(1, 2));
        assertThat(p1.items()).extracting(t -> t.description().value()).containsExactly("t3", "t2");
        assertThat(p1.page()).isEqualTo(1);

        PageResult<Transaction> p2 = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(2, 2));
        assertThat(p2.items()).extracting(t -> t.description().value()).containsExactly("t1");
    }

    @Test
    void pageOutOfRangeReturnsEmptyItemsWithRequestedPageAndSize() {
        adapter.save(tx(UUID.randomUUID(), TransactionType.EXPENSE, "1.00", "HOUSING", "uno", D15, BASE));
        flushAndClear();

        PageResult<Transaction> page = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(5, 3));
        assertThat(page.items()).isEmpty();
        assertThat(page.page()).isEqualTo(5);
        assertThat(page.size()).isEqualTo(3);
        assertThat(page.totalElements()).isEqualTo(1);
        assertThat(page.totalPages()).isEqualTo(1);
    }

    @Test
    void emptyRangeYieldsEmptyPage() {
        PageResult<Transaction> page = adapter.findByPeriod(DECEMBER, Optional.empty(), new PageQuery(0, 10));
        assertThat(page.items()).isEmpty();
        assertThat(page.totalElements()).isZero();
        assertThat(page.totalPages()).isZero();
    }
}
