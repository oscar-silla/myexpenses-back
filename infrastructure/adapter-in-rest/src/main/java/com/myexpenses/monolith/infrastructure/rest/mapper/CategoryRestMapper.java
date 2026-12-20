package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.application.in.model.ListCategoriesQuery;
import com.myexpenses.monolith.application.in.model.UpdateCategoryCommand;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.CategoryName;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryListResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryQuery;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryRef;
import com.myexpenses.monolith.infrastructure.rest.error.InvalidRequestException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CategoryRestMapper {

	private final TransactionTypeMapper typeMapper;

	public ListCategoriesQuery toQuery(PeriodQuery period, TransactionType type) {
		return new ListCategoriesQuery(period, type);
	}

	public com.myexpenses.monolith.application.in.model.CreateCategoryCommand toCommand(
			com.myexpenses.monolith.infrastructure.rest.dto.CreateCategoryCommand request) {
		return new com.myexpenses.monolith.application.in.model.CreateCategoryCommand(
				typeMapper.toDomain(request.getType()), new CategoryName(request.getName()),
				new HexColor(request.getColor()));
	}

	public UpdateCategoryCommand toCommand(com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type,
			String code, com.myexpenses.monolith.infrastructure.rest.dto.UpdateCategoryCommand request) {
		if (request.getName() == null && request.getColor() == null) {
			throw new InvalidRequestException("body", "must contain at least one field");
		}
		return new UpdateCategoryCommand(toKey(type, code),
				request.getName() == null ? null : new CategoryName(request.getName()),
				request.getColor() == null ? null : new HexColor(request.getColor()));
	}

	public CategoryKey toKey(com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type, String code) {
		try {
			return new CategoryKey(new CategoryCode(code), typeMapper.toDomain(type));
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new InvalidRequestException("code", "must not be blank");
		}
	}

	public CategoryListResponse toResponse(List<CategoryActivity> activity) {
		return new CategoryListResponse(activity.stream().map(this::toQueryDto).toList());
	}

	public CategoryRef toRef(Category category) {
		return new CategoryRef(category.key().code().value(), category.name(), category.color().value());
	}

	public com.myexpenses.monolith.infrastructure.rest.dto.Category toDto(Category category) {
		return new com.myexpenses.monolith.infrastructure.rest.dto.Category(category.key().code().value(), category.name(),
				typeMapper.toDto(category.key().type()), category.color().value());
	}

	private CategoryQuery toQueryDto(CategoryActivity activity) {
		Category category = activity.category();
		return new CategoryQuery(category.key().code().value(), category.name(), typeMapper.toDto(category.key().type()),
				category.color().value(), activity.transactionCount(), activity.total().amount(),
				activity.total().currency().getCurrencyCode());
	}
}
