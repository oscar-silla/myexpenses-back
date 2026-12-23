package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Un dato persistido con fecha fuera del rango admitido debe seguir leyendose. No necesita BD. */
class TransactionDateRestoreMapperTest {

    @ParameterizedTest
    @ValueSource(strings = {"1800-01-01", "1899-12-31", "2101-01-01"})
    void toDomainDoesNotValidateTheDateRange(LocalDate date) {
        TransactionEntity entity = new TransactionEntity();
        entity.setId(UUID.randomUUID());
        entity.setType(TransactionType.EXPENSE);
        entity.setAmount(new BigDecimal("10.00"));
        entity.setCurrency("EUR");
        entity.setCategoryCode("GROCERIES");
        entity.setDescription("antiguo");
        entity.setDate(date);
        entity.setCreatedAt(Instant.parse("2001-01-01T00:00:00Z"));

        assertThat(new TransactionEntityMapper().toDomain(entity).date()).isEqualTo(date);
    }
}
