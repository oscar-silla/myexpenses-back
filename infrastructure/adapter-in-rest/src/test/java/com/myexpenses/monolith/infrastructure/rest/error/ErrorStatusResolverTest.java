package com.myexpenses.monolith.infrastructure.rest.error;

import static org.assertj.core.api.Assertions.assertThat;

import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
import com.myexpenses.monolith.domain.exception.CategoryInUseException;
import com.myexpenses.monolith.domain.exception.CategoryAlreadyExistsException;
import com.myexpenses.monolith.domain.exception.CategoryInUseException;
import com.myexpenses.monolith.domain.exception.CategoryNotFoundException;
import com.myexpenses.monolith.domain.exception.CategoryTypeMismatchException;
import com.myexpenses.monolith.domain.exception.DomainException;
import com.myexpenses.monolith.domain.exception.ErrorKind;
import com.myexpenses.monolith.domain.exception.InvalidAmountException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ErrorStatusResolverTest {

	private final ErrorStatusResolver resolver = new ErrorStatusResolver();

	@Test
	void validationIs400() {
		assertThat(resolver.resolve(new InvalidAmountException("x"))).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	void notFoundIs404() {
		assertThat(resolver.resolve(new CategoryNotFoundException("x"))).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void conflictIs409() {
		assertThat(resolver.resolve(new CategoryAlreadyExistsException("x"))).isEqualTo(HttpStatus.CONFLICT);
		assertThat(resolver.resolve(new CategoryInUseException("x"))).isEqualTo(HttpStatus.CONFLICT);
	}

	@Test
	void conflictIs409() {
		assertThat(resolver.resolve(new CategoryAlreadyExistsException("x"))).isEqualTo(HttpStatus.CONFLICT);
		assertThat(resolver.resolve(new CategoryInUseException("x"))).isEqualTo(HttpStatus.CONFLICT);
	}

	@Test
	void businessRuleIs422() {
		assertThat(resolver.resolve(new CategoryTypeMismatchException("x")))
				.isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
	}

	@Test
	void everyErrorKindHasAMapping() {
		for (ErrorKind kind : ErrorKind.values()) {
			DomainException ex = new DomainException("x") {
				@Override
				public String code() {
					return "X";
				}

				@Override
				public ErrorKind kind() {
					return kind;
				}
			};
			assertThat(resolver.resolve(ex)).isNotEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
		}
	}
}
