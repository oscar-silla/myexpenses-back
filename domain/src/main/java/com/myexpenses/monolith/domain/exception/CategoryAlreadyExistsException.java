package com.myexpenses.monolith.domain.exception;

public class CategoryAlreadyExistsException extends DomainException {

    public CategoryAlreadyExistsException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "CATEGORY_ALREADY_EXISTS";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.CONFLICT;
    }
}
