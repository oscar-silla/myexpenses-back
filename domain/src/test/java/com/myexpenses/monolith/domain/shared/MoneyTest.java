package com.myexpenses.monolith.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import java.math.BigDecimal;
import java.util.Currency;
import org.junit.jupiter.api.Test;

class MoneyTest {

    private static final Currency USD = Currency.getInstance("USD");

    @Test
    void normalizesToScaleTwo() {
        assertThat(Money.eur(new BigDecimal("1.5")).amount()).isEqualByComparingTo("1.50");
        assertThat(Money.eur(new BigDecimal("1.5")).amount().scale()).isEqualTo(2);
        assertThat(Money.eur(new BigDecimal("100")).amount().scale()).isEqualTo(2);
    }

    @Test
    void acceptsTrailingZerosBeyondScale() {
        Money money = Money.eur(new BigDecimal("1.230"));
        assertThat(money.amount()).isEqualTo(new BigDecimal("1.23"));
        assertThat(money.amount().scale()).isEqualTo(2);
    }

    @Test
    void rejectsMoreThanTwoSignificantDecimals() {
        assertThatThrownBy(() -> Money.eur(new BigDecimal("1.234"))).isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> Money.eur(new BigDecimal("0.005"))).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void rejectsNulls() {
        assertThatThrownBy(() -> new Money(null, USD)).isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> new Money(BigDecimal.ONE, null)).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void eurUsesEuroCurrency() {
        assertThat(Money.eur(BigDecimal.TEN).currency()).isEqualTo(Currency.getInstance("EUR"));
    }

    @Test
    void zeroIsNotPositive() {
        Money zero = Money.zero(USD);
        assertThat(zero.amount()).isEqualByComparingTo("0.00");
        assertThat(zero.isPositive()).isFalse();
    }

    @Test
    void addAndSubtract() {
        Money a = Money.eur(new BigDecimal("10.10"));
        Money b = Money.eur(new BigDecimal("0.20"));
        assertThat(a.add(b)).isEqualTo(Money.eur(new BigDecimal("10.30")));
        assertThat(a.subtract(b)).isEqualTo(Money.eur(new BigDecimal("9.90")));
        assertThat(b.subtract(a).isPositive()).isFalse();
    }

    @Test
    void negateAndIsPositive() {
        Money a = Money.eur(new BigDecimal("5.00"));
        assertThat(a.isPositive()).isTrue();
        assertThat(a.negate().isPositive()).isFalse();
        assertThat(a.negate().amount()).isEqualByComparingTo("-5.00");
        assertThat(a.negate().negate()).isEqualTo(a);
    }

    @Test
    void mixedCurrenciesRejected() {
        Money eur = Money.eur(BigDecimal.ONE);
        Money usd = new Money(BigDecimal.ONE, USD);
        assertThatThrownBy(() -> eur.add(usd)).isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> eur.subtract(usd)).isInstanceOf(InvalidAmountException.class);
        assertThatThrownBy(() -> eur.add(null)).isInstanceOf(InvalidAmountException.class);
    }

    @Test
    void equalityIgnoresInputScale() {
        assertThat(Money.eur(new BigDecimal("1.0"))).isEqualTo(Money.eur(new BigDecimal("1.00")));
    }
}
