package com.myexpenses.monolith.infrastructure.rest.controller;

import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.port.CreateTransactionInputPort;
import com.myexpenses.monolith.application.in.port.DeleteTransactionInputPort;
import com.myexpenses.monolith.application.in.port.GetTransactionInputPort;
import com.myexpenses.monolith.application.in.port.ListTransactionsInputPort;
import com.myexpenses.monolith.application.in.port.UpdateTransactionInputPort;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.infrastructure.rest.api.TransactionsApi;
import com.myexpenses.monolith.infrastructure.rest.dto.CreateTransactionRequest;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionPageResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionResponse;
import com.myexpenses.monolith.infrastructure.rest.dto.TransactionType;
import com.myexpenses.monolith.infrastructure.rest.dto.UpdateTransactionRequest;
import com.myexpenses.monolith.infrastructure.rest.mapper.TransactionRestMapper;
import java.net.URI;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class TransactionController implements TransactionsApi {

	private static final String TRANSACTIONS_PATH = "/api/v1/transactions/";

	private final CreateTransactionInputPort createTransaction;
	private final ListTransactionsInputPort listTransactions;
	private final GetTransactionInputPort getTransaction;
	private final UpdateTransactionInputPort updateTransaction;
	private final DeleteTransactionInputPort deleteTransaction;
	private final TransactionRestMapper mapper;

	@Override
	public ResponseEntity<TransactionResponse> createTransaction(CreateTransactionRequest request) {
		log.info("Creating transaction type={} categoryCode={} date={}", request.getType(),
				request.getCategoryCode(), request.getDate());
		TransactionView view = createTransaction.create(mapper.toCommand(request));
		TransactionResponse response = mapper.toResponse(view);
		log.info("Transaction created id={}", response.getId());
		return ResponseEntity.created(URI.create(TRANSACTIONS_PATH + response.getId())).body(response);
	}

	@Override
	public ResponseEntity<TransactionPageResponse> listTransactions(String yearMonth, LocalDate from, LocalDate to,
			TransactionType type, Integer page, Integer size) {
		log.info("Listing transactions yearMonth={} from={} to={} type={} page={} size={}",
				yearMonth, from, to, type, page, size);
		var result = listTransactions.list(mapper.toQuery(yearMonth, from, to, type, page, size));
		return ResponseEntity.ok(mapper.toPageResponse(result));
	}

	@Override
	public ResponseEntity<TransactionResponse> getTransaction(UUID id) {
		log.info("Getting transaction id={}", id);
		TransactionView view = getTransaction.get(new TransactionId(id));
		return ResponseEntity.ok(mapper.toResponse(view));
	}

	@Override
	public ResponseEntity<TransactionResponse> updateTransaction(UUID id, UpdateTransactionRequest request) {
		log.info("Updating transaction id={} type={} categoryCode={} date={}", id, request.getType(),
				request.getCategoryCode(), request.getDate());
		TransactionView view = updateTransaction.update(mapper.toCommand(id, request));
		log.info("Transaction updated id={}", id);
		return ResponseEntity.ok(mapper.toResponse(view));
	}

	@Override
	public ResponseEntity<Void> deleteTransaction(UUID id) {
		log.info("Deleting transaction id={}", id);
		deleteTransaction.delete(new TransactionId(id));
		log.info("Transaction deleted id={}", id);
		return ResponseEntity.noContent().build();
	}
}
