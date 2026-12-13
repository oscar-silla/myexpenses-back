package com.myexpenses.monolith.infrastructure.persistence;

import static com.myexpenses.monolith.infrastructure.persistence.TestTx.BASE;
import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryEntity;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryJpaId;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryEntityMapper;
import com.myexpenses.monolith.infrastructure.persistence.mapper.TransactionEntityMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Tests unitarios de los mappers (sin base de datos). */
class EntityMappersTest {

    private final TransactionEntityMapper txMapper = new TransactionEntityMapper();
    private final CategoryEntityMapper categoryMapper = new CategoryEntityMapper();

    @Test
    void transactionDomainToEntityAndBack() {
        UUID id = UUID.randomUUID();
        Transaction tx = TestTx.tx(id, TransactionType.EXPENSE, "142.30", "GROCERIES", "Compra",
                LocalDate.of(2026, 12, 5), BASE);

        TransactionEntity e = txMapper.toEntity(tx);
        assertThat(e.getId()).isEqualTo(id);
        assertThat(e.getType()).isEqualTo(TransactionType.EXPENSE);
        assertThat(e.getAmount()).isEqualByComparingTo("142.30");
        assertThat(e.getCurrency()).isEqualTo("EUR");
        assertThat(e.getCategoryCode()).isEqualTo("GROCERIES");
        assertThat(e.getDescription()).isEqualTo("Compra");
        assertThat(e.getDate()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(e.getCreatedAt()).isEqualTo(BASE);

        assertThat(txMapper.toDomain(e)).isEqualTo(tx);
    }

    @Test
    void transactionToDomainRestoresWithoutRegeneratingIdOrDates() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.parse("2001-02-03T04:05:06Z");
        LocalDate date = LocalDate.of(2001, 2, 3);
        TransactionEntity e = new TransactionEntity();
        e.setId(id);
        e.setType(TransactionType.INCOME);
        e.setAmount(new BigDecimal("5"));
        e.setCurrency("EUR");
        e.setCategoryCode("SALARY");
        e.setDescription("x");
        e.setDate(date);
        e.setCreatedAt(createdAt);

        Transaction tx = txMapper.toDomain(e);
        assertThat(tx.id().value()).isEqualTo(id);
        assertThat(tx.date()).isEqualTo(date);
        assertThat(tx.createdAt()).isEqualTo(createdAt);
        assertThat(tx.amount().amount()).isEqualByComparingTo("5.00");
        assertThat(tx.amount().amount().scale()).isEqualTo(2);
    }

    @Test
    void transactionToDomainTrimsPaddedCurrency() {
        TransactionEntity e = new TransactionEntity();
        e.setId(UUID.randomUUID());
        e.setType(TransactionType.INCOME);
        e.setAmount(new BigDecimal("1.00"));
        e.setCurrency("EUR ");
        e.setCategoryCode("SALARY");
        e.setDescription("x");
        e.setDate(LocalDate.of(2026, 12, 1));
        e.setCreatedAt(BASE);
        assertThat(txMapper.toDomain(e).amount().currency().getCurrencyCode()).isEqualTo("EUR");
    }

    @Test
    void categoryEntityToDomainTrimsColorAndMapsKey() {
        CategoryEntity e = new CategoryEntity();
        e.setId(new CategoryJpaId("SALARY", TransactionType.INCOME));
        e.setName("Nómina");
        e.setColor("#22553B ");
        e.setSortOrder((short) 1);

        Category c = categoryMapper.toDomain(e);
        assertThat(c.key()).isEqualTo(new CategoryKey(new CategoryCode("SALARY"), TransactionType.INCOME));
        assertThat(c.name()).isEqualTo("Nómina");
        assertThat(c.color()).isEqualTo(new HexColor("#22553B"));
        assertThat(c.sortOrder()).isEqualTo(1);
    }
}
