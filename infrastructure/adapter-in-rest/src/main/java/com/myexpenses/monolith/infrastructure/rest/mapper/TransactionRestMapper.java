package com.myexpenses.monolith.infrastructure.rest.mapper;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.in.model.CreateTransactionCommand;
import com.myexpenses.monolith.application.in.model.ListTransactionsQuery;
import com.myexpenses.monolith.application.in.model.TransactionPage;
import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.model.UpdateTransactionCommand;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.infrastructure.rest.dto.CreateTransactionRequest;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionPageResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.UpdateTransactionRequest;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import com.myexpenses.monolith.infrastructure.rest.error.InvalidRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TransactionRestMapper {

	private final TransactionTypeMapper typeMapper;
	private final PeriodQueryMapper periodMapper;
	private final CategoryRestMapper categoryMapper;

	public CreateTransactionCommand toCommand(CreateTransactionRequest request) {
		return new CreateTransactionCommand(
				typeMapper.toDomain(request.getType()),
				Money.eur(request.getAmount()),
				toCategoryCode(request.getCategoryCode()),
				new Description(request.getDescription()),
				request.getDate());
	}

	public UpdateTransactionCommand toCommand(UUID id, UpdateTransactionRequest request) {
		return new UpdateTransactionCommand(
				new TransactionId(id),
				typeMapper.toDomain(request.getType()),
				Money.eur(request.getAmount()),
				toCategoryCode(request.getCategoryCode()),
				new Description(request.getDescription()),
				request.getDate());
	}

	public ListTransactionsQuery toQuery(String yearMonth, LocalDate from, LocalDate to,
			com.myexpenses.monolith.infrastructure.rest.dto.TransactionType type, Integer page, Integer size) {
		return new ListTransactionsQuery(
				periodMapper.toDomain(yearMonth, from, to),
				typeMapper.toDomain(type),
				new PageQuery(page, size));
	}

	public TransactionResponse toResponse(TransactionView view) {
		Transaction tx = view.transaction();
		return new TransactionResponse(
				tx.id().value(),
				typeMapper.toDto(tx.type()),
				tx.amount().amount(),
				tx.signedAmount().amount(),
				tx.amount().currency().getCurrencyCode(),
				tx.description().value(),
				tx.date(),
				categoryMapper.toRef(view.category()),
				tx.createdAt().atOffset(ZoneOffset.UTC));
	}

	public TransactionPageResponse toPageResponse(TransactionPage result) {
		var page = result.page();
		return new TransactionPageResponse(
				periodMapper.toDto(result.range()),
				page.items().stream().map(this::toResponse).toList(),
				page.page(),
				page.size(),
				page.totalElements(),
				page.totalPages());
	}

	private CategoryCode toCategoryCode(String code) {
		try {
			return new CategoryCode(code);
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new InvalidRequestException("categoryCode", "must not be blank");
		}
	}
}
