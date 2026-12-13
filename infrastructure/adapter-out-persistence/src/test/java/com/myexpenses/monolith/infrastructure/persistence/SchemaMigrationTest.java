package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

class SchemaMigrationTest extends AbstractPostgresIT {

    @Autowired
    JdbcTemplate jdbc;

    /** Ejecuta la sentencia dentro de un savepoint y exige violacion de integridad; deja la transaccion usable. */
    private void assertRejected(Runnable statement) {
        jdbc.execute("SAVEPOINT sp");
        try {
            assertThatThrownBy(statement::run).isInstanceOf(DataIntegrityViolationException.class);
        } finally {
            jdbc.execute("ROLLBACK TO SAVEPOINT sp");
        }
    }

    private void insertTx(String type, String amount, String category) {
        jdbc.update("INSERT INTO transactions (id, type, amount, category_code, description, transaction_date, created_at)"
                + " VALUES (?, ?, ?::numeric, ?, 'x', CURRENT_DATE, now())",
                UUID.randomUUID(), type, amount, category);
    }

    @Test
    void migrationsV1toV3AreApplied() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT version, success FROM flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank");
        assertThat(rows).extracting(r -> r.get("version")).containsExactly("1", "2", "3");
        assertThat(rows).allSatisfy(r -> assertThat(r.get("success")).isEqualTo(true));
    }

    @Test
    void seedHasExactlyEightCategories() {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT code, type, name, color, sort_order FROM categories ORDER BY type, sort_order");
        assertThat(rows).hasSize(8);
        assertThat(rows).extracting(r -> r.get("code") + "|" + r.get("type") + "|" + r.get("name") + "|"
                + String.valueOf(r.get("color")).trim() + "|" + r.get("sort_order"))
                .containsExactly(
                        "HOUSING|EXPENSE|Vivienda|#A23E28|1",
                        "GROCERIES|EXPENSE|Alimentación|#C85A42|2",
                        "LEISURE|EXPENSE|Ocio|#733C40|3",
                        "TRANSPORT|EXPENSE|Transporte|#B57B52|4",
                        "UTILITIES|EXPENSE|Suministros|#7A7368|5",
                        "SALARY|INCOME|Nómina|#22553B|1",
                        "FREELANCE|INCOME|Freelance|#4E8264|2",
                        "INVESTMENTS|INCOME|Inversiones|#82B796|3");
    }

    @Test
    void primaryKeyIsCodeAndType() {
        List<String> cols = jdbc.queryForList(
                "SELECT a.attname FROM pg_index i JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY(i.indkey)"
                        + " WHERE i.indrelid = 'categories'::regclass AND i.indisprimary ORDER BY a.attname",
                String.class);
        assertThat(cols).containsExactlyInAnyOrder("code", "type");
        // mismo code con otro type es valido; duplicado exacto no
        jdbc.update("INSERT INTO categories (code, type, name, color, sort_order) VALUES ('GROCERIES','INCOME','Otro','#000000',9)");
        assertRejected(() -> jdbc.update(
                "INSERT INTO categories (code, type, name, color, sort_order) VALUES ('GROCERIES','EXPENSE','Otro2','#000000',9)"));
    }

    @Test
    void foreignKeyRejectsCategoryOfDifferentType() {
        assertRejected(() -> insertTx("INCOME", "10.00", "GROCERIES"));
        assertRejected(() -> insertTx("EXPENSE", "10.00", "UNKNOWN"));
    }

    @Test
    void validTransactionIsAccepted() {
        insertTx("EXPENSE", "10.50", "GROCERIES");
        insertTx("INCOME", "1000.00", "SALARY");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT currency FROM transactions LIMIT 1", String.class)).isEqualTo("EUR");
    }

    @Test
    void amountMustBePositive() {
        assertRejected(() -> insertTx("EXPENSE", "0", "GROCERIES"));
        assertRejected(() -> insertTx("EXPENSE", "-5.00", "GROCERIES"));
    }

    @Test
    void typeCheckRejectsInvalidValues() {
        assertRejected(() -> insertTx("TRANSFER", "10.00", "GROCERIES"));
        assertRejected(() -> jdbc.update(
                "INSERT INTO categories (code, type, name, color, sort_order) VALUES ('X','OTHER','X','#000000',1)"));
    }

    @Test
    void colorFormatIsChecked() {
        for (String bad : List.of("000000", "#12345", "#GGGGGG", "#abcdef")) {
            assertRejected(() -> jdbc.update(
                    "INSERT INTO categories (code, type, name, color, sort_order) VALUES ('BAD','EXPENSE','Bad" + bad
                            + "', ?, 9)", bad));
        }
    }
}
