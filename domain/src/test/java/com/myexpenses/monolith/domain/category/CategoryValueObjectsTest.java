package com.myexpenses.monolith.domain.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CategoryValueObjectsTest {

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void categoryCodeRejectsBlank(String value) {
        assertThatThrownBy(() -> new CategoryCode(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void categoryCodeRejectsNullAndAcceptsValid() {
        assertThatThrownBy(() -> new CategoryCode(null)).isInstanceOf(NullPointerException.class);
        assertThat(new CategoryCode("FOOD").value()).isEqualTo("FOOD");
    }

    @ParameterizedTest
    @ValueSource(strings = {"#000000", "#FFFFFF", "#1A2B3C"})
    void hexColorValid(String value) {
        assertThat(new HexColor(value).value()).isEqualTo(value);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "000000", "#FFF", "#GGGGGG", "#1234567", "#12345", "#1a2b3c", " #FFFFFF", "#FFFFFF\n"})
    void hexColorInvalid(String value) {
        assertThatThrownBy(() -> new HexColor(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hexColorRejectsNull() {
        assertThatThrownBy(() -> new HexColor(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void categoryKeyRejectsNulls() {
        assertThatThrownBy(() -> new CategoryKey(null, TransactionType.INCOME)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new CategoryKey(new CategoryCode("X"), null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void categoryKeyEqualityByCodeAndType() {
        CategoryKey a = new CategoryKey(new CategoryCode("X"), TransactionType.INCOME);
        assertThat(a).isEqualTo(new CategoryKey(new CategoryCode("X"), TransactionType.INCOME));
        assertThat(a).isNotEqualTo(new CategoryKey(new CategoryCode("X"), TransactionType.EXPENSE));
    }

    @Test
    void categoryAccepts() {
        Category income = category("SALARY", TransactionType.INCOME, 1);
        assertThat(income.accepts(TransactionType.INCOME)).isTrue();
        assertThat(income.accepts(TransactionType.EXPENSE)).isFalse();
    }

    @Test
    void categoryRejectsNulls() {
        HexColor color = new HexColor("#000000");
        CategoryKey key = new CategoryKey(new CategoryCode("X"), TransactionType.INCOME);
        assertThatThrownBy(() -> new Category(null, "n", color, 1)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Category(key, null, color, 1)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Category(key, "n", null, 1)).isInstanceOf(NullPointerException.class);
    }

    static Category category(String code, TransactionType type, int order) {
        return new Category(new CategoryKey(new CategoryCode(code), type), code, new HexColor("#112233"), order);
    }
}
