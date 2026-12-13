package com.myexpenses.monolith.domain.transaction;

public enum TransactionType {
    INCOME(new PositiveSign()),
    EXPENSE(new NegativeSign());

    private final AmountSign sign;

    TransactionType(AmountSign sign) {
        this.sign = sign;
    }

    public AmountSign sign() {
        return sign;
    }
}
