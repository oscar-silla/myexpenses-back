package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryListResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryRef;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CategoryRestMapper {

	private final TransactionTypeMapper typeMapper;

	/** Orden: por tipo (orden del enum, INCOME primero) y sortOrder; con filtro solo ese tipo. */
	public CategoryListResponse toResponse(CategoryCatalog catalog, Optional<TransactionType> type) {
		List<TransactionType> types = type.map(List::of).orElseGet(() -> Arrays.asList(TransactionType.values()));
		List<com.myexpenses.monolith.infrastructure.rest.dto.Category> items = types.stream()
				.flatMap(t -> catalog.byType(t).stream())
				.map(this::toDto)
				.toList();
		return new CategoryListResponse(items);
	}

	public CategoryRef toRef(Category category) {
		return new CategoryRef(category.key().code().value(), category.name(), category.color().value());
	}

	private com.myexpenses.monolith.infrastructure.rest.dto.Category toDto(Category category) {
		return new com.myexpenses.monolith.infrastructure.rest.dto.Category(category.key().code().value(), category.name(),
				typeMapper.toDto(category.key().type()), category.color().value());
	}
}
