package com.myexpenses.monolith.domain.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.exception.CategoryTypeMismatchException;
import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class TransactionFactoryTest {

    private static final Instant NOW = Instant.parse("2026-03-15T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final Category FOOD =
            new Category(new CategoryKey(new CategoryCode("FOOD"), TransactionType.EXPENSE), "Food", new HexColor("#112233"), 1);
    private static final Category SALARY =
            new Category(new CategoryKey(new CategoryCode("SALARY"), TransactionType.INCOME), "Salary", new HexColor("#445566"), 1);

    private final TransactionFactory factory = new TransactionFactory(CLOCK);

    private static Money eur(String v) {
        return Money.eur(new BigDecimal(v));
    }

    @Test
    void nullDateUsesTodayFromClock() {
        Transaction t = factory.create(TransactionType.EXPENSE, eur("10.00"), FOOD, new Description("Lunch"), null);
        assertThat(t.date()).isEqualTo(LocalDate.of(2026, 3, 15));
    }

    @Test
    void nullDateRespectsClockZoneAtYearBoundary() {
        Clock madrid = Clock.fixed(Instant.parse("2026-12-31T23:30:00Z"), ZoneId.of("Europe/Madrid"));
        Transaction t = new TransactionFactory(madrid)
                .create(TransactionType.EXPENSE, eur("10.00"), FOOD, new Description("Lunch"), null);
        assertThat(t.date()).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void givenDateIsRespectedIncludingFuture() {
        LocalDate past = LocalDate.of(2020, 1, 1);
        LocalDate future = LocalDate.of(2030, 6, 30);
        assertThat(factory.create(TransactionType.EXPENSE, eur("1"), FOOD, new Description("a"), past).date()).isEqualTo(past);
        assertThat(factory.create(TransactionType.EXPENSE, eur("1"), FOOD, new Description("a"), future).date()).isEqualTo(future);
    }

    @Test
    void createdAtComesFromClockAndIdIsGenerated() {
        Transaction a = factory.create(TransactionType.INCOME, eur("5"), SALARY, new Description("Pay"), null);
        Transaction b = factory.create(TransactionType.INCOME, eur("5"), SALARY, new Description("Pay"), null);
        assertThat(a.createdAt()).isEqualTo(NOW);
        assertThat(a.id()).isNotNull().isNotEqualTo(b.id());
        assertThat(a.categoryCode()).isEqualTo(new CategoryCode("SALARY"));
    }

    @Test
    void categoryNotAcceptingTypeIsRejected() {
        assertThatThrownBy(() -> factory.create(TransactionType.INCOME, eur("5"), FOOD, new Description("x"), null))
                .isInstanceOf(CategoryTypeMismatchException.class);
        assertThatThrownBy(() -> factory.create(TransactionType.EXPENSE, eur("5"), SALARY, new Description("x"), null))
                .isInstanceOf(CategoryTypeMismatchException.class);
    }

    @Test
    void zeroOrNegativeAmountIsRejected() {
        assertThatThrownBy(() -> factory.create(TransactionType.EXPENSE, eur("0"), FOOD, new Description("x"), null))
                .isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> factory.create(TransactionType.EXPENSE, eur("-1.00"), FOOD, new Description("x"), null))
                .isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void signedAmountAndCategoryKey() {
        Transaction expense = factory.create(TransactionType.EXPENSE, eur("12.50"), FOOD, new Description("x"), null);
        Transaction income = factory.create(TransactionType.INCOME, eur("12.50"), SALARY, new Description("x"), null);
        assertThat(expense.signedAmount()).isEqualTo(eur("-12.50"));
        assertThat(income.signedAmount()).isEqualTo(eur("12.50"));
        assertThat(expense.categoryKey()).isEqualTo(FOOD.key());
        assertThat(income.categoryKey()).isEqualTo(SALARY.key());
    }

    @Test
    void restoreKeepsGivenValuesWithoutGeneratingAnything() {
        TransactionId id = TransactionId.newId();
        Instant created = Instant.parse("2001-01-01T00:00:00Z");
        LocalDate date = LocalDate.of(2001, 1, 2);
        Transaction t = TransactionFactory.restore(id, TransactionType.EXPENSE, eur("3"), new CategoryCode("FOOD"),
                new Description("old"), date, created);
        assertThat(t.id()).isEqualTo(id);
        assertThat(t.date()).isEqualTo(date);
        assertThat(t.createdAt()).isEqualTo(created);
    }

    @Test
    void restoreIsStaticAndIndependentOfClock() {
        // El Clock del factory de test es NOW (2026-03-15); restore no debe usarlo ni necesita instancia.
        Instant created = Instant.parse("2001-01-01T00:00:00Z");
        LocalDate date = LocalDate.of(2001, 1, 2);
        TransactionId id = TransactionId.newId();
        Transaction t = TransactionFactory.restore(id, TransactionType.EXPENSE, eur("3"), new CategoryCode("FOOD"),
                new Description("old"), date, created);
        assertThat(t.id()).isEqualTo(id);
        assertThat(t.date()).isEqualTo(date);
        assertThat(t.createdAt()).isEqualTo(created).isNotEqualTo(NOW);
        assertThat(t.date()).isNotEqualTo(LocalDate.of(2026, 3, 15));
    }

    @Test
    void nullClockRejected() {
        assertThatThrownBy(() -> new TransactionFactory(null)).isInstanceOf(NullPointerException.class);
    }
}
