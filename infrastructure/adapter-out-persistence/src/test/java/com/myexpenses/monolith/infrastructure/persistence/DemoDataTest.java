package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/** Verifica el script repetible de demo aplicado junto a las migraciones (perfil demo). */
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/demo")
class DemoDataTest extends AbstractPostgresIT {

    private static final String ID_PREFIX = "0b7d4c11-3f7e-4a0b-8c2d-6a9e5b1f0e";

    @Autowired
    JdbcTemplate jdbc;

    private BigDecimal sumByType(String type) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(amount),0) FROM transactions WHERE type = ?", BigDecimal.class, type);
    }

    @Test
    void insertsNineTransactionsWithFixedIds() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions", Integer.class)).isEqualTo(9);
        List<String> ids = jdbc.queryForList("SELECT id::text FROM transactions ORDER BY id", String.class);
        assertThat(ids).containsExactly(ID_PREFIX + "21", ID_PREFIX + "22", ID_PREFIX + "23", ID_PREFIX + "24",
                ID_PREFIX + "25", ID_PREFIX + "26", ID_PREFIX + "27", ID_PREFIX + "28", ID_PREFIX + "29");
    }

    @Test
    void allDatesInDecember2026() {
        Integer outside = jdbc.queryForObject(
                "SELECT count(*) FROM transactions WHERE transaction_date NOT BETWEEN DATE '2026-12-01' AND DATE '2026-12-31'",
                Integer.class);
        assertThat(outside).isZero();
    }

    @Test
    void allRowsRespectCategoryForeignKey() {
        Integer orphans = jdbc.queryForObject(
                "SELECT count(*) FROM transactions t LEFT JOIN categories c ON c.code = t.category_code AND c.type = t.type"
                        + " WHERE c.code IS NULL", Integer.class);
        assertThat(orphans).isZero();
    }

    @Test
    void totalsAndBalanceMatch() {
        BigDecimal income = sumByType("INCOME");
        BigDecimal expense = sumByType("EXPENSE");
        assertThat(income).isEqualByComparingTo("3420.00");
        assertThat(expense).isEqualByComparingTo("1645.80");
        assertThat(income.subtract(expense)).isEqualByComparingTo("1774.20");
    }

    @Test
    void sumsByCategoryMatch() {
        Map<String, BigDecimal> sums = new HashMap<>();
        jdbc.query("SELECT category_code, SUM(amount) s FROM transactions GROUP BY category_code",
                rs -> { sums.put(rs.getString(1), rs.getBigDecimal(2)); });
        Map<String, String> expected = Map.of("SALARY", "2650.00", "FREELANCE", "620.00", "INVESTMENTS", "150.00",
                "HOUSING", "850.00", "GROCERIES", "342.30", "LEISURE", "230.00", "UTILITIES", "128.50",
                "TRANSPORT", "95.00");
        assertThat(sums).hasSameSizeAs(expected);
        expected.forEach((cat, amount) -> assertThat(sums.get(cat)).as(cat).isEqualByComparingTo(amount));
    }

    @Test
    void rentAndMercadonaOnExpectedDates() {
        assertThat(jdbc.queryForObject(
                "SELECT transaction_date::text FROM transactions WHERE description = 'Alquiler'", String.class))
                .isEqualTo("2026-12-01");
        Map<String, Object> mercadona = jdbc.queryForMap(
                "SELECT amount, transaction_date::text AS d FROM transactions WHERE description = 'Compra Mercadona'");
        assertThat((BigDecimal) mercadona.get("amount")).isEqualByComparingTo("142.30");
        assertThat(mercadona.get("d")).isEqualTo("2026-12-11");
    }

    @Test
    void rerunningScriptIsIdempotent() throws Exception {
        String sql = new ClassPathResource("db/demo/R__demo_transactions_2026_12.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        jdbc.execute(sql);
        jdbc.execute(sql);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions", Integer.class)).isEqualTo(9);
        assertThat(sumByType("INCOME")).isEqualByComparingTo("3420.00");
    }
}
