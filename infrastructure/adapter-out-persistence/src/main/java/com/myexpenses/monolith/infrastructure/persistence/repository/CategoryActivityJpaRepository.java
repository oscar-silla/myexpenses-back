package com.myexpenses.monolith.infrastructure.persistence.repository;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.entity.CategoryEntity;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryActivityJpaRepository extends JpaRepository<CategoryEntity, com.myexpenses.monolith.infrastructure.persistence.entity.CategoryJpaId> {

    /**
     * Single aggregated query. The date filter lives in the ON clause (not WHERE) so categories
     * without transactions in the period are kept with count 0 and total 0.
     */
    @Query("""
            select new com.myexpenses.monolith.infrastructure.persistence.repository.CategoryActivityRow(
                c.id.code, c.id.type, c.name, c.color, c.sortOrder, count(t.id), coalesce(sum(t.amount), 0))
            from CategoryEntity c
            left join TransactionEntity t
                on t.categoryCode = c.id.code and t.type = c.id.type
                and t.date between :from and :to
            where c.id.type in :types
            group by c.id.code, c.id.type, c.name, c.color, c.sortOrder
            """)
    List<CategoryActivityRow> findWithActivity(
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("types") Collection<TransactionType> types);
}
