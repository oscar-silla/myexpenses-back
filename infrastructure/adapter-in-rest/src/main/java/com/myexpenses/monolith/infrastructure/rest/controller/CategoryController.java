package com.myexpenses.monolith.infrastructure.rest.controller;

import com.myexpenses.monolith.application.in.model.DeleteCategoryCommand;
import com.myexpenses.monolith.application.in.port.CreateCategoryInputPort;
import com.myexpenses.monolith.application.in.port.DeleteCategoryInputPort;
import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.application.in.port.UpdateCategoryInputPort;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import com.myexpenses.monolith.infrastructure.rest.api.CategoriesApi;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryListResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.CreateCategoryCommand;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.dto.UpdateCategoryCommand;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.PeriodQueryMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class CategoryController implements CategoriesApi {

	private final ListCategoriesInputPort listCategories;
	private final CreateCategoryInputPort createCategory;
	private final UpdateCategoryInputPort updateCategory;
	private final DeleteCategoryInputPort deleteCategory;
	private final CategoryRestMapper mapper;
	private final PeriodQueryMapper periodMapper;
	private final TransactionTypeMapper typeMapper;

	@Override
	public ResponseEntity<CategoryListResponse> listCategories(String yearMonth, LocalDate from, LocalDate to,
			TransactionType type) {
		log.info("Listing categories yearMonth={} from={} to={} type={}", yearMonth, from, to, type);
		List<CategoryActivity> activity = listCategories.listCategories(
				mapper.toQuery(periodMapper.toDomain(yearMonth, from, to), typeMapper.toDomain(type)));
		return ResponseEntity.ok(mapper.toResponse(activity));
	}

	@Override
	public ResponseEntity<com.myexpenses.monolith.infrastructure.rest.dto.Category> createCategory(
			CreateCategoryCommand request) {
		log.info("Creating category type={}", request.getType());
		Category created = createCategory.create(mapper.toCommand(request));
		URI location = URI.create("/api/v1/categories/" + created.key().type().name() + "/" + created.key().code().value());
		return ResponseEntity.created(location).body(mapper.toDto(created));
	}

	@Override
	public ResponseEntity<com.myexpenses.monolith.infrastructure.rest.dto.Category> updateCategory(TransactionType type,
			String code, UpdateCategoryCommand request) {
		log.info("Updating category type={} code={}", type, code);
		Category updated = updateCategory.update(mapper.toCommand(type, code, request));
		return ResponseEntity.ok(mapper.toDto(updated));
	}

	@Override
	public ResponseEntity<Void> deleteCategory(TransactionType type, String code, Boolean deleteTransactions) {
		boolean withTransactions = Boolean.TRUE.equals(deleteTransactions);
		log.info("Deleting category type={} code={} deleteTransactions={}", type, code, withTransactions);
		deleteCategory.delete(new DeleteCategoryCommand(mapper.toKey(type, code), withTransactions));
		return ResponseEntity.noContent().build();
	}
}
