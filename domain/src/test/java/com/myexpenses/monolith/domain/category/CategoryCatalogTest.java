package com.myexpenses.monolith.domain.category;

import static com.myexpenses.monolith.domain.category.CategoryValueObjectsTest.category;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.exception.ErrorKind;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.List;
import org.junit.jupiter.api.Test;

class CategoryCatalogTest {

    private final Category salary = category("SALARY", TransactionType.INCOME, 2);
    private final Category gift = category("GIFT", TransactionType.INCOME, 1);
    private final Category food = category("FOOD", TransactionType.EXPENSE, 3);
    private final Category rent = category("RENT", TransactionType.EXPENSE, 1);
    private final CategoryCatalog catalog = new CategoryCatalog(List.of(salary, gift, food, rent));

    @Test
    void findPresentAndAbsent() {
        assertThat(catalog.find(food.key())).contains(food);
        assertThat(catalog.find(new CategoryKey(new CategoryCode("NOPE"), TransactionType.EXPENSE))).isEmpty();
    }

    @Test
    void sameCodeDifferentTypeIsDifferentKey() {
        assertThat(catalog.find(new CategoryKey(new CategoryCode("FOOD"), TransactionType.INCOME))).isEmpty();
    }

    @Test
    void getRequiredReturnsOrThrows() {
        assertThat(catalog.getRequired(rent.key())).isEqualTo(rent);
        CategoryKey missing = new CategoryKey(new CategoryCode("NOPE"), TransactionType.INCOME);
        assertThatThrownBy(() -> catalog.getRequired(missing)).isInstanceOf(CategoryNotFoundException.class)
                .hasMessageContaining("NOPE");
    }

    @Test
    void byTypeFiltersAndSortsBySortOrder() {
        assertThat(catalog.byType(TransactionType.INCOME)).containsExactly(gift, salary);
        assertThat(catalog.byType(TransactionType.EXPENSE)).containsExactly(rent, food);
    }

    @Test
    void byTypeEmptyWhenNone() {
        assertThat(new CategoryCatalog(List.of(salary)).byType(TransactionType.EXPENSE)).isEmpty();
    }

    @Test
    void getRequiredReturnsOrThrowsNotFound() {
        assertThat(catalog.getRequired(rent.key())).isEqualTo(rent);
        CategoryKey missing = new CategoryKey(new CategoryCode("NOPE"), TransactionType.INCOME);
        assertThatThrownBy(() -> catalog.getRequired(missing))
                .isInstanceOfSatisfying(CategoryNotFoundException.class, e -> {
                    assertThat(e.kind()).isEqualTo(ErrorKind.NOT_FOUND);
                    assertThat(e.code()).isEqualTo("CATEGORY_NOT_FOUND");
                    assertThat(e.getMessage()).contains("NOPE");
                });
    }

    @Test
    void ensureNameAvailablePassesForFreeName() {
        assertThatCode(() -> catalog.ensureNameAvailable(TransactionType.EXPENSE, new CategoryName("Ocio")))
                .doesNotThrowAnyException();
    }

    @Test
    void ensureNameAvailableFailsForSameNormalizedNameAndType() {
        assertThatThrownBy(() -> catalog.ensureNameAvailable(TransactionType.EXPENSE, new CategoryName(" rént ")))
                .isInstanceOfSatisfying(CategoryAlreadyExistsException.class, e -> {
                    assertThat(e.kind()).isEqualTo(ErrorKind.CONFLICT);
                    assertThat(e.code()).isEqualTo("CATEGORY_ALREADY_EXISTS");
                });
    }

    @Test
    void ensureNameAvailableIsPerType() {
        // "FOOD" existe como EXPENSE, pero no como INCOME.
        assertThatCode(() -> catalog.ensureNameAvailable(TransactionType.INCOME, new CategoryName("food")))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> catalog.ensureNameAvailable(TransactionType.EXPENSE, new CategoryName("food")))
                .isInstanceOf(CategoryAlreadyExistsException.class);
    }

    @Test
    void ensureNameAvailableWithExclusionIgnoresOwnKey() {
        assertThatCode(() -> catalog.ensureNameAvailable(TransactionType.EXPENSE, new CategoryName("food"), food.key()))
                .doesNotThrowAnyException();
    }

    @Test
    void ensureNameAvailableWithExclusionStillFailsForOtherCategory() {
        assertThatThrownBy(() -> catalog.ensureNameAvailable(TransactionType.EXPENSE, new CategoryName("rent"),
                food.key())).isInstanceOf(CategoryAlreadyExistsException.class);
    }

    @Test
    void renamingSaludToLowercaseExcludingOwnKeyIsValid() {
        Category salud = category("SALUD", TransactionType.EXPENSE, 1).rename(new CategoryName("Salud"));
        CategoryCatalog withSalud = new CategoryCatalog(List.of(salud));
        CategoryName lower = new CategoryName("salud");
        assertThatThrownBy(() -> withSalud.ensureNameAvailable(TransactionType.EXPENSE, lower))
                .isInstanceOf(CategoryAlreadyExistsException.class);
        assertThatCode(() -> withSalud.ensureNameAvailable(TransactionType.EXPENSE, lower, salud.key()))
                .doesNotThrowAnyException();
    }

    @Test
    void nextSortOrderIsMaxPlusOnePerType() {
        assertThat(catalog.nextSortOrder(TransactionType.INCOME)).isEqualTo(3);
        assertThat(catalog.nextSortOrder(TransactionType.EXPENSE)).isEqualTo(4);
    }

    @Test
    void nextSortOrderIsOneWhenTypeIsEmpty() {
        assertThat(new CategoryCatalog(List.of()).nextSortOrder(TransactionType.INCOME)).isEqualTo(1);
        assertThat(new CategoryCatalog(List.of(salary)).nextSortOrder(TransactionType.EXPENSE)).isEqualTo(1);
    }

    @Test
    void duplicateKeysRejected() {
        Category dup = category("SALARY", TransactionType.INCOME, 9);
        assertThatThrownBy(() -> new CategoryCatalog(List.of(salary, dup))).isInstanceOf(IllegalStateException.class);
    }
}
