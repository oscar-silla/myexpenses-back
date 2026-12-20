package com.myexpenses.monolith.domain.exception;

public class CategoryInUseException extends DomainException {

    public CategoryInUseException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "CATEGORY_IN_USE";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.CONFLICT;
    }
}
