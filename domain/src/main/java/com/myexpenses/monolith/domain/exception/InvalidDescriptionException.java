package com.myexpenses.monolith.domain.exception;

public class InvalidDescriptionException extends DomainException {

    public InvalidDescriptionException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "INVALID_DESCRIPTION";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.VALIDATION;
    }
}
