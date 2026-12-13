package com.myexpenses.monolith.domain.shared;

import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

public record Money(BigDecimal amount, Currency currency) {

    private static final int SCALE = 2;
    private static final Currency EUR = Currency.getInstance("EUR");

    public Money {
        if (amount == null || currency == null) {
            throw new InvalidAmountException("Amount and currency are required");
        }
        if (amount.stripTrailingZeros().scale() > SCALE) {
            throw new InvalidAmountException("Amount must have at most " + SCALE + " decimal places");
        }
        amount = amount.setScale(SCALE, RoundingMode.HALF_EVEN);
    }

    public static Money eur(BigDecimal amount) {
        return new Money(amount, EUR);
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return normalized(amount.add(other.amount));
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return normalized(amount.subtract(other.amount));
    }

    public Money negate() {
        return new Money(amount.negate(), currency);
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    private Money normalized(BigDecimal value) {
        return new Money(value.setScale(SCALE, RoundingMode.HALF_EVEN), currency);
    }

    private void requireSameCurrency(Money other) {
        if (other == null || !currency.equals(other.currency)) {
            throw new InvalidAmountException("Cannot operate on different currencies");
        }
    }
}
