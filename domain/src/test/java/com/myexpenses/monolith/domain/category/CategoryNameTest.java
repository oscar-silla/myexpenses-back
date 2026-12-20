package com.myexpenses.monolith.domain.category;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.exception.InvalidCategoryNameException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CategoryNameTest {

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> new CategoryName(null)).isInstanceOf(InvalidCategoryNameException.class);
    }

    @ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"", " ", "     "})
    void rejectsEmptyAfterTrim(String raw) {
        assertThatThrownBy(() -> new CategoryName(raw)).isInstanceOf(InvalidCategoryNameException.class);
    }

    @Test
    void acceptsOneCharacter() {
        assertThat(new CategoryName("a").value()).isEqualTo("a");
    }

    @Test
    void acceptsSixtyCharacters() {
        String sixty = "x".repeat(60);
        assertThat(new CategoryName(sixty).value()).isEqualTo(sixty);
    }

    @Test
    void rejectsSixtyOneCharacters() {
        assertThatThrownBy(() -> new CategoryName("x".repeat(61))).isInstanceOf(InvalidCategoryNameException.class);
    }

    @Test
    void trimsBeforeValidatingLength() {
        String sixty = "x".repeat(60);
        assertThat(new CategoryName("   " + sixty + "  ").value()).isEqualTo(sixty);
        assertThatThrownBy(() -> new CategoryName("  " + "x".repeat(61) + " "))
                .isInstanceOf(InvalidCategoryNameException.class);
    }

    @Test
    void valueIsTrimmedButKeepsCase() {
        assertThat(new CategoryName("  Salud ").value()).isEqualTo("Salud");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "  Alimentación   y Hogar |alimentacion y hogar",
            "Año|año",
            "SALUD|salud",
            "Salúd|salud",
            "Ocio\t y   Cine|ocio y cine"
    })
    void normalizedForm(String raw, String expected) {
        assertThat(new CategoryName(raw).normalized()).isEqualTo(expected);
    }

    @Test
    void enyeIsDifferentFromN() {
        assertThat(new CategoryName("Año").sameNameAs(new CategoryName("Ano"))).isFalse();
        assertThat(new CategoryName("Año").normalized()).isNotEqualTo(new CategoryName("Ano").normalized());
    }

    @Test
    void saludVariantsAreTheSameName() {
        CategoryName salud = new CategoryName("Salud");
        assertThat(salud.sameNameAs(new CategoryName("SALUD"))).isTrue();
        assertThat(salud.sameNameAs(new CategoryName("Salúd"))).isTrue();
        assertThat(salud.sameNameAs(new CategoryName("Salud 2"))).isFalse();
    }

    @Test
    void sameNameAsNullIsFalse() {
        assertThat(new CategoryName("Salud").sameNameAs(null)).isFalse();
    }
}
