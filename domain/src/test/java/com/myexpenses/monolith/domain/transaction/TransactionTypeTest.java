package com.myexpenses.monolith.domain.transaction;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TransactionTypeTest {

    private final Money magnitude = Money.eur(new BigDecimal("12.50"));

    @Test
    void incomeIsPositive() {
        Money signed = TransactionType.INCOME.sign().apply(magnitude);
        assertThat(signed.amount()).isEqualByComparingTo("12.50");
        assertThat(TransactionType.INCOME.sign()).isInstanceOf(PositiveSign.class);
    }

    @Test
    void expenseIsNegative() {
        Money signed = TransactionType.EXPENSE.sign().apply(magnitude);
        assertThat(signed.amount()).isEqualByComparingTo("-12.50");
        assertThat(TransactionType.EXPENSE.sign()).isInstanceOf(NegativeSign.class);
    }

    @Test
    void signsDirectly() {
        assertThat(new PositiveSign().apply(magnitude)).isEqualTo(magnitude);
        assertThat(new NegativeSign().apply(magnitude)).isEqualTo(magnitude.negate());
    }
}
