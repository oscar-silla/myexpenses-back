package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import org.springframework.stereotype.Component;

@Component
public class TransactionTypeMapper {

	public TransactionType toDomain(com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type) {
		if (type == null) {
			return null;
		}
		return TransactionType.valueOf(type.name());
	}

	public com.myexpenses.monolith.infrastructure.rest.dto.TransactionType toDto(TransactionType type) {
		return com.myexpenses.monolith.infrastructure.rest.dto.TransactionType.valueOf(type.name());
	}
}
