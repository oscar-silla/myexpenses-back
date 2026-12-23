package com.myexpenses.monolith.domain.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.exception.ErrorKind;
import com.myexpenses.monolith.domain.exception.InvalidTransactionDateException;
import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TransactionDateRangeTest {

    private static final Category FOOD = new Category(
            new CategoryKey(new CategoryCode("FOOD"), TransactionType.EXPENSE), "Food", new HexColor("#112233"), 1);
    private static final Money TEN = Money.eur(new BigDecimal("10.00"));
    private static final Description DESCRIPTION = new Description("x");
    private static final Instant CREATED = Instant.parse("2026-03-15T10:00:00Z");

    private final TransactionFactory factory = new TransactionFactory(Clock.fixed(CREATED, ZoneOffset.UTC));

    private static Transaction restored(LocalDate date) {
        return TransactionFactory.restore(TransactionId.newId(), TransactionType.EXPENSE, TEN,
                new CategoryCode("FOOD"), DESCRIPTION, date, CREATED);
    }

    private Transaction create(LocalDate date) {
        return factory.create(TransactionType.EXPENSE, TEN, FOOD, DESCRIPTION, date);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1900-01-01", "2100-12-31"})
    void createAndEditAcceptInclusiveLimits(LocalDate date) {
        assertThat(create(date).date()).isEqualTo(date);
        assertThat(restored(LocalDate.of(2026, 1, 1)).edit(FOOD, TEN, DESCRIPTION, date).date()).isEqualTo(date);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1899-12-31", "2101-01-01"})
    void createAndEditRejectDatesOutsideTheRange(LocalDate date) {
        Transaction current = restored(LocalDate.of(2026, 1, 1));

        assertThatThrownBy(() -> create(date)).isInstanceOfSatisfying(InvalidTransactionDateException.class, e -> {
            assertThat(e.code()).isEqualTo("INVALID_DATE");
            assertThat(e.kind()).isEqualTo(ErrorKind.VALIDATION);
        });
        assertThatThrownBy(() -> current.edit(FOOD, TEN, DESCRIPTION, date))
                .isInstanceOf(InvalidTransactionDateException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1899-12-31", "2101-01-01"})
    void restoreDoesNotValidateTheRangeAndOldDataCanBeCorrected(LocalDate date) {
        Transaction old = restored(date);

        assertThat(old.date()).isEqualTo(date);
        assertThat(old.edit(FOOD, TEN, DESCRIPTION, LocalDate.of(2026, 1, 1)).date())
                .isEqualTo(LocalDate.of(2026, 1, 1));
    }
}
