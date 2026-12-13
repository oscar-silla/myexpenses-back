package com.myexpenses.monolith.domain.exception;

public class InvalidAmountException extends DomainException {

    public InvalidAmountException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "INVALID_AMOUNT";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.VALIDATION;
    }
}
