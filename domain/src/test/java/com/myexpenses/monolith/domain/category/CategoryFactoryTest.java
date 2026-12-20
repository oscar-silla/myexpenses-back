package com.myexpenses.monolith.domain.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;

class CategoryFactoryTest {

    private static final CategoryKey KEY = new CategoryKey(new CategoryCode("GROCERIES"), TransactionType.EXPENSE);
    private static final HexColor COLOR = new HexColor("#22C55E");
    private static final CategoryCodeGenerator FIXED = () -> new CategoryCode("fixedcode");

    private final CategoryFactory factory = new CategoryFactory(FIXED);

    @Test
    void createUsesGeneratedCodeTypeNameColorAndSortOrder() {
        Category c = factory.create(TransactionType.INCOME, new CategoryName("  Nómina "), COLOR, 4);
        assertThat(c.key()).isEqualTo(new CategoryKey(new CategoryCode("fixedcode"), TransactionType.INCOME));
        assertThat(c.name()).isEqualTo("Nómina");
        assertThat(c.color()).isEqualTo(COLOR);
        assertThat(c.sortOrder()).isEqualTo(4);
    }

    @Test
    void createCallsGeneratorOncePerCategory() {
        int[] calls = {0};
        CategoryFactory counting = new CategoryFactory(() -> new CategoryCode("c" + calls[0]++));
        Category a = counting.create(TransactionType.EXPENSE, new CategoryName("A"), COLOR, 1);
        Category b = counting.create(TransactionType.EXPENSE, new CategoryName("B"), COLOR, 2);
        assertThat(a.key().code().value()).isEqualTo("c0");
        assertThat(b.key().code().value()).isEqualTo("c1");
    }

    @Test
    void createRejectsNullName() {
        assertThatThrownBy(() -> factory.create(TransactionType.EXPENSE, null, COLOR, 1))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void constructorRejectsNullGenerator() {
        assertThatThrownBy(() -> new CategoryFactory(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void restoreKeepsAllValues() {
        Category c = CategoryFactory.restore(KEY, "Supermercado", COLOR, 3);
        assertThat(c.key()).isEqualTo(KEY);
        assertThat(c.name()).isEqualTo("Supermercado");
        assertThat(c.color()).isEqualTo(COLOR);
        assertThat(c.sortOrder()).isEqualTo(3);
    }

    @Test
    void restoreEqualsEquivalentConstructedCategory() {
        assertThat(CategoryFactory.restore(KEY, "Supermercado", COLOR, 3))
                .isEqualTo(new Category(KEY, "Supermercado", COLOR, 3));
    }

    @Test
    void restoreRejectsNulls() {
        assertThatThrownBy(() -> CategoryFactory.restore(null, "n", COLOR, 1)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> CategoryFactory.restore(KEY, null, COLOR, 1)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> CategoryFactory.restore(KEY, "n", null, 1)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void renameAndRecolorKeepKeyAndSortOrder() {
        Category base = CategoryFactory.restore(KEY, "Super", COLOR, 3);
        Category renamed = base.rename(new CategoryName(" Mercado "));
        assertThat(renamed.name()).isEqualTo("Mercado");
        assertThat(renamed.key()).isEqualTo(KEY);
        assertThat(renamed.sortOrder()).isEqualTo(3);
        Category recolored = base.recolor(new HexColor("#000000"));
        assertThat(recolored.color()).isEqualTo(new HexColor("#000000"));
        assertThat(recolored.name()).isEqualTo("Super");
    }
}
