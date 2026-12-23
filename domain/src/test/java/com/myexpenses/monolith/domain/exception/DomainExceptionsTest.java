package com.myexpenses.monolith.domain.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DomainExceptionsTest {

    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of(new TransactionNotFoundException("m"), "TRANSACTION_NOT_FOUND", ErrorKind.NOT_FOUND),
                Arguments.of(new CategoryNotFoundException("m"), "CATEGORY_NOT_FOUND", ErrorKind.NOT_FOUND),
                Arguments.of(new CategoryTypeMismatchException("m"), "CATEGORY_TYPE_MISMATCH", ErrorKind.BUSINESS_RULE),
                Arguments.of(new CategoryAlreadyExistsException("m"), "CATEGORY_ALREADY_EXISTS", ErrorKind.CONFLICT),
                Arguments.of(new CategoryInUseException("m"), "CATEGORY_IN_USE", ErrorKind.CONFLICT),
                Arguments.of(new InvalidCategoryNameException("m"), "VALIDATION_ERROR", ErrorKind.VALIDATION),
                Arguments.of(new InvalidAmountException("m"), "INVALID_AMOUNT", ErrorKind.VALIDATION),
                Arguments.of(new InvalidDescriptionException("m"), "INVALID_DESCRIPTION", ErrorKind.VALIDATION),
                Arguments.of(new InvalidPeriodException("m"), "INVALID_PERIOD", ErrorKind.VALIDATION),
                Arguments.of(new InvalidTransactionDateException("m"), "INVALID_DATE", ErrorKind.VALIDATION));
    }

    @ParameterizedTest
    @MethodSource("cases")
    void codeKindAndMessage(DomainException ex, String code, ErrorKind kind) {
        assertThat(ex.code()).isEqualTo(code);
        assertThat(ex.kind()).isEqualTo(kind);
        assertThat(ex.getMessage()).isEqualTo("m");
        assertThat(ex).isInstanceOf(RuntimeException.class);
    }

    @Test
    void errorKindIncludesConflict() {
        assertThat(ErrorKind.values()).contains(ErrorKind.CONFLICT);
    }
}
