package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.Optional;
import org.springframework.stereotype.Component;

/** Convierte el enum generado del contrato en el del dominio (mismos nombres) y viceversa. */
@Component
public class TransactionTypeMapper {

	public TransactionType toDomain(com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type) {
		return TransactionType.valueOf(type.name());
	}

	public Optional<TransactionType> toDomainOptional(com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type) {
		return Optional.ofNullable(type).map(this::toDomain);
	}

	public com.myexpenses.monolith.infrastructure.rest.dto.TransactionType toDto(TransactionType type) {
		return com.myexpenses.monolith.infrastructure.rest.dto.TransactionType.valueOf(type.name());
	}
}
