package com.myexpenses.monolith.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryActivityMapper;
import com.myexpenses.monolith.infrastructure.persistence.mapper.CategoryActivityMapperImpl;
import com.myexpenses.monolith.infrastructure.persistence.repository.CategoryActivityRow;
import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Component;

class CategoryActivityMapperTest {

    private final CategoryActivityMapper mapper = new CategoryActivityMapperImpl();

    private static CategoryActivityRow row(String color, long count, String total) {
        return new CategoryActivityRow("HOUSING", TransactionType.EXPENSE, "Vivienda", color, (short) 3, count,
                new BigDecimal(total));
    }

    @Test
    void mapsRowToCategoryActivity() {
        CategoryActivity result = mapper.toDomain(row("#112233", 4, "850.25"));

        assertThat(result.category().key().code().value()).isEqualTo("HOUSING");
        assertThat(result.category().key().type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(result.category().name()).isEqualTo("Vivienda");
        assertThat(result.category().color().value()).isEqualTo("#112233");
        assertThat(result.category().sortOrder()).isEqualTo(3);
        assertThat(result.transactionCount()).isEqualTo(4);
        assertThat(result.total().amount()).isEqualByComparingTo("850.25");
        assertThat(result.total().currency()).isEqualTo(Currency.getInstance("EUR"));
    }

    @Test
    void trimsPaddingOfCharColor() {
        assertThat(mapper.toDomain(row("  #112233 ", 1, "1.00")).category().color().value()).isEqualTo("#112233");
    }

    @Test
    void zeroTotalAndCountAreMapped() {
        CategoryActivity result = mapper.toDomain(row("#112233", 0, "0.00"));

        assertThat(result.transactionCount()).isZero();
        assertThat(result.total().amount()).isEqualByComparingTo("0");
        assertThat(result.total().currency()).isEqualTo(Currency.getInstance("EUR"));
    }

    @Test
    void invalidColorThrowsIllegalArgument() {
        assertThatThrownBy(() -> mapper.toDomain(row("not-a-color", 1, "1.00")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void generatedImplementationExistsAndIsASpringComponent() {
        assertThat(CategoryActivityMapper.class).isAssignableFrom(CategoryActivityMapperImpl.class);
        assertThat(CategoryActivityMapperImpl.class.isAnnotationPresent(Component.class)).isTrue();
    }
}
