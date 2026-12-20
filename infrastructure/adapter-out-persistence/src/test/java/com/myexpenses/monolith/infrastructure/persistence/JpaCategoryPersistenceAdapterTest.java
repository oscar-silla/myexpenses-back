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
    @Autowired
    jakarta.persistence.EntityManager em;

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

    private static final String HEX32 = "0123456789abcdef0123456789abcdef";

    private Category newCategory(String code, TransactionType type, String name, String color, int sort) {
        return new Category(new CategoryKey(new CategoryCode(code), type), name, new HexColor(color), sort);
    }

    @Test
    void saveStoresCategoryWithGeneratedStyleCodeOf32Hex() {
        Category saved = adapter.save(newCategory(HEX32, TransactionType.EXPENSE, "Salud", "#AABBCC", 6));
        em.flush();
        em.clear();

        assertThat(saved.key().code().value()).hasSize(32);
        assertThat(jdbc.queryForObject("SELECT name FROM categories WHERE code = ? AND type = 'EXPENSE'",
                String.class, HEX32)).isEqualTo("Salud");
        assertThat(jdbc.queryForObject("SELECT color FROM categories WHERE code = ? AND type = 'EXPENSE'",
                String.class, HEX32)).isEqualTo("#AABBCC");
        assertThat(jdbc.queryForObject("SELECT sort_order FROM categories WHERE code = ?",
                Integer.class, HEX32)).isEqualTo(6);
        assertThat(find(adapter.findAll(), HEX32, TransactionType.EXPENSE).name()).isEqualTo("Salud");
    }

    @Test
    void updateChangesNameAndColorOnly() {
        adapter.save(newCategory(HEX32, TransactionType.INCOME, "Regalos", "#111111", 7));
        em.flush();
        em.clear();

        Category updated = adapter.update(newCategory(HEX32, TransactionType.INCOME, "Regalos y premios", "#FFEEDD", 99));
        em.flush();
        em.clear();

        assertThat(updated.name()).isEqualTo("Regalos y premios");
        assertThat(updated.color().value()).isEqualTo("#FFEEDD");
        assertThat(jdbc.queryForObject("SELECT name FROM categories WHERE code = ?", String.class, HEX32))
                .isEqualTo("Regalos y premios");
        assertThat(jdbc.queryForObject("SELECT color FROM categories WHERE code = ?", String.class, HEX32))
                .isEqualTo("#FFEEDD");
        assertThat(jdbc.queryForObject("SELECT sort_order FROM categories WHERE code = ?", Integer.class, HEX32))
                .isEqualTo(7);
    }

    @Test
    void updateOfMissingCategoryFails() {
        Category missing = newCategory("NOPE", TransactionType.EXPENSE, "X", "#000000", 1);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> adapter.update(missing))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void deleteRemovesOnlyThatCategory() {
        adapter.save(newCategory("DUP", TransactionType.INCOME, "Dup ingreso", "#111111", 8));
        adapter.save(newCategory("DUP", TransactionType.EXPENSE, "Dup gasto", "#222222", 8));
        em.flush();
        em.clear();

        adapter.delete(new CategoryKey(new CategoryCode("DUP"), TransactionType.INCOME));
        em.flush();
        em.clear();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM categories WHERE code = 'DUP'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT type FROM categories WHERE code = 'DUP'", String.class)).isEqualTo("EXPENSE");
        assertThat(adapter.findAll()).hasSize(9);
    }

    @Test
    void duplicateExactNameInSameTypeViolatesUniqueConstraint() {
        adapter.save(newCategory(HEX32, TransactionType.EXPENSE, "Salud", "#AABBCC", 6));
        em.flush();

        Throwable thrown = org.assertj.core.api.Assertions.catchThrowable(() -> {
            adapter.save(newCategory("fedcba9876543210fedcba9876543210", TransactionType.EXPENSE, "Salud", "#AABBCC", 7));
            em.flush();
        });

        assertThat(thrown).isNotNull();
        Throwable root = thrown;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        assertThat(root.getMessage()).contains("uq_categories_type_name");
    }

    @Test
    void sameNameInDifferentTypeIsAllowed() {
        adapter.save(newCategory(HEX32, TransactionType.EXPENSE, "Varios", "#AABBCC", 6));
        adapter.save(newCategory("fedcba9876543210fedcba9876543210", TransactionType.INCOME, "Varios", "#AABBCC", 6));
        em.flush();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM categories WHERE name = 'Varios'", Integer.class)).isEqualTo(2);
    }
}
