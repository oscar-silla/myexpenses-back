package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

/** Sin el perfil demo (solo db/migration) no se cargan transacciones. */
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration")
class NoDemoDataTest extends AbstractPostgresIT {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void transactionsEmptyWithoutDemoLocation() {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM transactions", Integer.class)).isZero();
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE script LIKE 'R__%'", Integer.class)).isZero();
    }
}
