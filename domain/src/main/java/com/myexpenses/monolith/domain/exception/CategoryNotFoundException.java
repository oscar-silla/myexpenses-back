package com.myexpenses.monolith.domain.exception;

public class CategoryNotFoundException extends DomainException {

    public CategoryNotFoundException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "CATEGORY_NOT_FOUND";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.NOT_FOUND;
    }
}
