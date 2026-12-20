package com.myexpenses.monolith.domain.exception;

public class InvalidCategoryNameException extends DomainException {

    public InvalidCategoryNameException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "VALIDATION_ERROR";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.VALIDATION;
    }
}
