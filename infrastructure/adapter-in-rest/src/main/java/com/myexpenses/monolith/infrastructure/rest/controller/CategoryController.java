package com.myexpenses.monolith.infrastructure.rest.controller;

import com.myexpenses.monolith.application.in.port.ListCategoriesInputPort;
import com.myexpenses.monolith.infrastructure.rest.api.CategoriesApi;
import com.myexpenses.monolith.infrastructure.rest.dto.CategoryListResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.mapper.CategoryRestMapper;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionTypeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class CategoryController implements CategoriesApi {

	private final ListCategoriesInputPort listCategories;
	private final CategoryRestMapper mapper;
	private final TransactionTypeMapper typeMapper;

	@Override
	public ResponseEntity<CategoryListResponse> listCategories(TransactionType type) {
		log.info("Listing categories type={}", type);
		return ResponseEntity.ok(mapper.toResponse(listCategories.listCategories(), typeMapper.toDomainOptional(type)));
	}
}
