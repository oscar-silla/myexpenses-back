package com.myexpenses.monolith.domain.statistics;

import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Currency;
import java.util.Map;
import java.util.Objects;

public record PeriodSummary(DateRange range, Money totalIncome, Money totalExpense, Money balance) {

    private static final Currency EUR = Currency.getInstance("EUR");

    public PeriodSummary {
        Objects.requireNonNull(range, "range");
        Objects.requireNonNull(totalIncome, "totalIncome");
        Objects.requireNonNull(totalExpense, "totalExpense");
        Objects.requireNonNull(balance, "balance");
    }

    /** Missing types count as zero; balance is the sum of the signed totals. */
    public static PeriodSummary create(DateRange range, Map<TransactionType, Money> totals) {
        Money income = totals.getOrDefault(TransactionType.INCOME, Money.zero(EUR));
        Money expense = totals.getOrDefault(TransactionType.EXPENSE, Money.zero(EUR));
        Money balance = TransactionType.INCOME.sign().apply(income)
                .add(TransactionType.EXPENSE.sign().apply(expense));
        return new PeriodSummary(range, income, expense, balance);
    }
}
