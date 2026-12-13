package com.myexpenses.monolith.infrastructure.rest.error;

import com.myexpenses.monolith.domain.exception.DomainException;
import com.myexpenses.monolith.domain.exception.ErrorKind;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Estrategia por ErrorKind: anadir un tipo de error es anadir una entrada, sin if/switch. */
@Component
public class ErrorStatusResolver {

	private final Map<ErrorKind, HttpStatus> statusByKind = new EnumMap<>(ErrorKind.class);

	public ErrorStatusResolver() {
		statusByKind.put(ErrorKind.VALIDATION, HttpStatus.BAD_REQUEST);
		// El contrato define 422 para CATEGORY_NOT_FOUND: no hay recursos direccionables por id en el MVP.
		statusByKind.put(ErrorKind.NOT_FOUND, HttpStatus.UNPROCESSABLE_CONTENT);
		statusByKind.put(ErrorKind.BUSINESS_RULE, HttpStatus.UNPROCESSABLE_CONTENT);
	}

	public HttpStatus resolve(DomainException exception) {
		return statusByKind.getOrDefault(exception.kind(), HttpStatus.INTERNAL_SERVER_ERROR);
	}
}
