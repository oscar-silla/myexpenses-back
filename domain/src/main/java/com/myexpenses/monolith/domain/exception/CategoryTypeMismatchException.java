package com.myexpenses.monolith.domain.exception;

public class CategoryTypeMismatchException extends DomainException {

    public CategoryTypeMismatchException(String message) {
        super(message);
    }

    @Override
    public String code() {
        return "CATEGORY_TYPE_MISMATCH";
    }

    @Override
    public ErrorKind kind() {
        return ErrorKind.BUSINESS_RULE;
    }
}
