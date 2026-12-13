package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.adapter.JpaCategoryPersistenceAdapter;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryEntityMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import({JpaCategoryPersistenceAdapter.class, CategoryEntityMapper.class})
class JpaCategoryPersistenceAdapterTest extends AbstractPostgresIT {

    @Autowired
    JpaCategoryPersistenceAdapter adapter;
    @Autowired
    JdbcTemplate jdbc;

    private Category find(List<Category> all, String code, TransactionType type) {
        return all.stream()
                .filter(c -> c.key().equals(new CategoryKey(new CategoryCode(code), type)))
                .findFirst().orElseThrow();
    }

    @Test
    void findAllReturnsEightSeededCategories() {
        List<Category> all = adapter.findAll();
        assertThat(all).hasSize(8);
        assertThat(all.stream().filter(c -> c.key().type() == TransactionType.INCOME)).hasSize(3);
        assertThat(all.stream().filter(c -> c.key().type() == TransactionType.EXPENSE)).hasSize(5);
    }

    @Test
    void mapsKeyColorNameAndSortOrder() {
        List<Category> all = adapter.findAll();
        Category salary = find(all, "SALARY", TransactionType.INCOME);
        assertThat(salary.name()).isEqualTo("Nómina");
        assertThat(salary.color()).isEqualTo(new HexColor("#22553B"));
        assertThat(salary.color().value()).hasSize(7);
        assertThat(salary.sortOrder()).isEqualTo(1);

        Category utilities = find(all, "UTILITIES", TransactionType.EXPENSE);
        assertThat(utilities.name()).isEqualTo("Suministros");
        assertThat(utilities.color().value()).isEqualTo("#7A7368");
        assertThat(utilities.sortOrder()).isEqualTo(5);
    }

    @Test
    void namesKeepAccents() {
        assertThat(adapter.findAll()).extracting(Category::name)
                .contains("Nómina", "Alimentación");
    }

    @Test
    void sameCodeWithDifferentTypeIsAnotherCategory() {
        jdbc.update("INSERT INTO categories (code,type,name,color,sort_order) VALUES ('OTHER','INCOME','Otros ingresos','#112233',9)");
        jdbc.update("INSERT INTO categories (code,type,name,color,sort_order) VALUES ('OTHER','EXPENSE','Otros gastos','#445566',9)");

        List<Category> all = adapter.findAll();
        assertThat(all).hasSize(10);
        assertThat(find(all, "OTHER", TransactionType.INCOME).name()).isEqualTo("Otros ingresos");
        assertThat(find(all, "OTHER", TransactionType.EXPENSE).name()).isEqualTo("Otros gastos");
    }
}
