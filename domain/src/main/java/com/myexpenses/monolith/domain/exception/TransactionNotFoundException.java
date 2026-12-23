package com.myexpenses.monolith.domain.exception;

public class TransactionNotFoundException extends DomainException {

    public TransactionNotFoundException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "TRANSACTION_NOT_FOUND";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.NOT_FOUND;
    }
}
