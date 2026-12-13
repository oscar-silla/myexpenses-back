package com.myexpenses.monolith.domain.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

class CategoryFactoryTest {

    private static final CategoryKey KEY = new CategoryKey(new CategoryCode("GROCERIES"), TransactionType.EXPENSE);
    private static final HexColor COLOR = new HexColor("#22C55E");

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
    void classIsFinalWithPrivateConstructor() throws Exception {
        assertThat(Modifier.isFinal(CategoryFactory.class.getModifiers())).isTrue();
        Constructor<?>[] ctors = CategoryFactory.class.getDeclaredConstructors();
        assertThat(ctors).hasSize(1);
        assertThat(Modifier.isPrivate(ctors[0].getModifiers())).isTrue();
    }
}
