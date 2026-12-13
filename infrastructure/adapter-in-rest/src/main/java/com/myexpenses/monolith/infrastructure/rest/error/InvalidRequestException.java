package com.myexpenses.monolith.infrastructure.rest.error;

import lombok.Getter;

/** Entrada del usuario invalida detectada en el adaptador (mapeo a tipos de dominio). */
@Getter
public class InvalidRequestException extends RuntimeException {

	private final String field;

	public InvalidRequestException(String field, String message) {
		super(message);
		this.field = field;
	}
}
