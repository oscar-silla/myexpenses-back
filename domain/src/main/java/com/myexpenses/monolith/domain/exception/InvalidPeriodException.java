package com.myexpenses.monolith.domain.exception;

public class InvalidPeriodException extends DomainException {

    public InvalidPeriodException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "INVALID_PERIOD";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.VALIDATION;
    }
}
