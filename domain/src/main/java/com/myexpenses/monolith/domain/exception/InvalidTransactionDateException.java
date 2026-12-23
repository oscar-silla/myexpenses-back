package com.myexpenses.monolith.domain.exception;

public class InvalidTransactionDateException extends DomainException {

    public InvalidTransactionDateException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "INVALID_DATE";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.VALIDATION;
    }
}
