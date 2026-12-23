package com.myexpenses.monolith.infrastructure.persistence.repository;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.entity.TransactionEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionJpaRepository extends JpaRepository<TransactionEntity, UUID> {

    Page<TransactionEntity> findByDateBetween(LocalDate from, LocalDate to, Pageable pageable);

    Page<TransactionEntity> findByDateBetweenAndType(
            LocalDate from, LocalDate to, TransactionType type, Pageable pageable);

    @Query("""
            select new com.myexpenses.monolith.infrastructure.persistence.repository.TypeTotalRow(t.type, sum(t.amount))
            from TransactionEntity t
            where t.date between :from and :to
            group by t.type
            """)
    List<TypeTotalRow> sumGroupedByType(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("""
            select new com.myexpenses.monolith.infrastructure.persistence.repository.CategoryTotalRow(t.categoryCode, sum(t.amount))
            from TransactionEntity t
            where t.date between :from and :to and t.type = :type
            group by t.categoryCode
            """)
    List<CategoryTotalRow> sumGroupedByCategory(
            @Param("from") LocalDate from, @Param("to") LocalDate to, @Param("type") TransactionType type);

    boolean existsByCategoryCodeAndType(String categoryCode, TransactionType type);

    @Modifying
    @Query("delete from TransactionEntity t where t.categoryCode = :code and t.type = :type")
    int deleteByCategory(@Param("code") String code, @Param("type") TransactionType type);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update TransactionEntity t
            set t.type = :type, t.amount = :amount, t.currency = :currency,
                t.categoryCode = :categoryCode, t.description = :description, t.date = :date
            where t.id = :id
            """)
    int updateById(
            @Param("id") UUID id,
            @Param("type") TransactionType type,
            @Param("amount") BigDecimal amount,
            @Param("currency") String currency,
            @Param("categoryCode") String categoryCode,
            @Param("description") String description,
            @Param("date") LocalDate date);

    @Modifying
    @Query("delete from TransactionEntity t where t.id = :id")
    int deleteByTransactionId(@Param("id") UUID id);
}
