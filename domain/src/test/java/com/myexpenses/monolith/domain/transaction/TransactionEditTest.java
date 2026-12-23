package com.myexpenses.monolith.domain.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TransactionEditTest {

    private static final Category FOOD = category("FOOD", TransactionType.EXPENSE);
    private static final Category SALARY = category("SALARY", TransactionType.INCOME);
    private static final LocalDate NEW_DATE = LocalDate.of(2026, 11, 2);

    private final Transaction original = new Transaction(TransactionId.newId(), TransactionType.EXPENSE, eur("10.00"),
            new CategoryCode("FOOD"), new Description("Lunch"), LocalDate.of(2026, 12, 1),
            Instant.parse("2026-12-01T10:00:00Z"));

    private static Category category(String code, TransactionType type) {
        return new Category(new CategoryKey(new CategoryCode(code), type), code, new HexColor("#112233"), 1);
    }

    private static Money eur(String value) {
        return Money.eur(new BigDecimal(value));
    }

    @Test
    void replacesEveryFieldKeepingIdAndCreatedAt() {
        Transaction edited = original.edit(SALARY, eur("99.90"), new Description("Pay"), NEW_DATE);

        assertThat(edited).isEqualTo(new Transaction(original.id(), TransactionType.INCOME, eur("99.90"),
                new CategoryCode("SALARY"), new Description("Pay"), NEW_DATE, original.createdAt()));
    }

    @Test
    void doesNotChangeTheOriginalInstance() {
        original.edit(SALARY, eur("99.90"), new Description("Pay"), NEW_DATE);

        assertThat(original.type()).isEqualTo(TransactionType.EXPENSE);
        assertThat(original.amount()).isEqualTo(eur("10.00"));
        assertThat(original.description()).isEqualTo(new Description("Lunch"));
    }

    @Test
    void changingFromExpenseToIncomeFlipsTheSignedAmountType() {
        Transaction edited = original.edit(SALARY, original.amount(), original.description(), original.date());

        assertThat(edited.type()).isEqualTo(TransactionType.INCOME);
        assertThat(edited.categoryKey()).isEqualTo(SALARY.key());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.00", "-1.00"})
    void rejectsNonPositiveAmounts(String amount) {
        assertThatThrownBy(() -> original.edit(FOOD, eur(amount), original.description(), NEW_DATE))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsNulls() {
        Description description = new Description("x");
        assertThatNullPointerException().isThrownBy(() -> original.edit(null, eur("1"), description, NEW_DATE));
        assertThatNullPointerException().isThrownBy(() -> original.edit(FOOD, null, description, NEW_DATE));
        assertThatNullPointerException().isThrownBy(() -> original.edit(FOOD, eur("1"), null, NEW_DATE));
        assertThatNullPointerException().isThrownBy(() -> original.edit(FOOD, eur("1"), description, null));
    }
}
