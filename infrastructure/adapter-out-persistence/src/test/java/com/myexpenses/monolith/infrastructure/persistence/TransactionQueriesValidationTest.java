package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThatCode;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import com.myexpenses.monolith.infrastructure.persistence.repository.TransactionJpaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

class TransactionQueriesValidationTest {

    private static SessionFactory sessionFactory;

    @BeforeAll
    static void bootHibernate() {
        var registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
                .build();
        sessionFactory = new MetadataSources(registry)
                .addAnnotatedClass(TransactionEntity.class)
                .buildMetadata()
                .buildSessionFactory();
    }

    @AfterAll
    static void close() {
        sessionFactory.close();
    }

    private static String jpql(String method, Class<?>... parameters) throws NoSuchMethodException {
        return TransactionJpaRepository.class.getMethod(method, parameters).getAnnotation(Query.class).value();
    }

    @Test
    void updateByIdIsValidJpql() throws Exception {
        String query = jpql("updateById", UUID.class, TransactionType.class, BigDecimal.class, String.class,
                String.class, String.class, LocalDate.class);
        try (Session session = sessionFactory.openSession()) {
            assertThatCode(() -> session.createMutationQuery(query)
                    .setParameter("id", UUID.randomUUID())
                    .setParameter("type", TransactionType.EXPENSE)
                    .setParameter("amount", BigDecimal.ONE)
                    .setParameter("currency", "EUR")
                    .setParameter("categoryCode", "GROCERIES")
                    .setParameter("description", "x")
                    .setParameter("date", LocalDate.of(2026, 12, 1)))
                    .doesNotThrowAnyException();
        }
    }

    @Test
    void deleteByTransactionIdIsValidJpql() throws Exception {
        String query = jpql("deleteByTransactionId", UUID.class);
        try (Session session = sessionFactory.openSession()) {
            assertThatCode(() -> session.createMutationQuery(query).setParameter("id", UUID.randomUUID()))
                    .doesNotThrowAnyException();
        }
    }
}
