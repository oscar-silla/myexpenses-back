package com.myexpenses.monolith.application.in.model;

import static com.myexpenses.monolith.application.in.model.ModelFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.myexpenses.monolith.application.common.pagination.PageQuery;
import com.myexpenses.monolith.application.common.pagination.PageResult;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InModelTest {

	private static final PageQuery PAGE = new PageQuery(0, 10);

	@Test
	void createCommandAllowsNullDate() {
		CreateTransactionCommand cmd = new CreateTransactionCommand(TransactionType.EXPENSE, AMOUNT, CODE,
				DESCRIPTION, null);
		assertThat(cmd.date()).isNull();
	}

	@Test
	void createCommandRejectsOtherNulls() {
		assertThatNullPointerException().isThrownBy(
				() -> new CreateTransactionCommand(null, AMOUNT, CODE, DESCRIPTION, DATE)).withMessage("type");
		assertThatNullPointerException().isThrownBy(
				() -> new CreateTransactionCommand(TransactionType.EXPENSE, null, CODE, DESCRIPTION, DATE))
				.withMessage("amount");
		assertThatNullPointerException().isThrownBy(
				() -> new CreateTransactionCommand(TransactionType.EXPENSE, AMOUNT, null, DESCRIPTION, DATE))
				.withMessage("categoryCode");
		assertThatNullPointerException().isThrownBy(
				() -> new CreateTransactionCommand(TransactionType.EXPENSE, AMOUNT, CODE, null, DATE))
				.withMessage("description");
	}

	@Test
	void listTransactionsQueryValidatesNullsAndAcceptsNullType() {
		assertThat(new ListTransactionsQuery(PERIOD, null, PAGE).type()).isNull();
		assertThat(new ListTransactionsQuery(PERIOD, TransactionType.INCOME, PAGE).type())
				.isEqualTo(TransactionType.INCOME);
		assertThatNullPointerException().isThrownBy(() -> new ListTransactionsQuery(null, null, PAGE));
		assertThatNullPointerException().isThrownBy(() -> new ListTransactionsQuery(PERIOD, null, null));
	}

	@Test
	void categoryBreakdownQueryValidatesNullsAndAcceptsNullType() {
		assertThat(new CategoryBreakdownQuery(PERIOD, null).type()).isNull();
		assertThat(new CategoryBreakdownQuery(PERIOD, TransactionType.EXPENSE).type())
				.isEqualTo(TransactionType.EXPENSE);
		assertThatNullPointerException().isThrownBy(() -> new CategoryBreakdownQuery(null, null));
	}

	@Test
	void transactionViewRejectsNulls() {
		assertThat(new TransactionView(transaction(), CATEGORY).category()).isEqualTo(CATEGORY);
		assertThatNullPointerException().isThrownBy(() -> new TransactionView(null, CATEGORY));
		assertThatNullPointerException().isThrownBy(() -> new TransactionView(transaction(), null));
	}

	@Test
	void transactionPageRejectsNulls() {
		PageResult<TransactionView> page = new PageResult<>(List.of(), 0, 10, 0);
		assertThat(new TransactionPage(RANGE, page).page()).isSameAs(page);
		assertThatNullPointerException().isThrownBy(() -> new TransactionPage(null, page));
		assertThatNullPointerException().isThrownBy(() -> new TransactionPage(RANGE, null));
	}

	@Test
	void categoryBreakdownResultRejectsNullRangeAndCopiesList() {
		assertThatNullPointerException().isThrownBy(() -> new CategoryBreakdownResult(null, List.of()));
		assertThatNullPointerException().isThrownBy(() -> new CategoryBreakdownResult(RANGE, null));
		List<com.myexpenses.monolith.domain.statistics.CategoryBreakdown> source = new ArrayList<>();
		CategoryBreakdownResult result = new CategoryBreakdownResult(RANGE, source);
		source.add(null);
		assertThat(result.breakdowns()).isEmpty();
	}

	@Test
	void updateCommandRejectsEveryNullIncludingDate() {
		TransactionId id = TransactionId.newId();
		TransactionType type = TransactionType.EXPENSE;
		assertThat(new UpdateTransactionCommand(id, type, AMOUNT, CODE, DESCRIPTION, DATE).id()).isEqualTo(id);
		assertThatNullPointerException().isThrownBy(
				() -> new UpdateTransactionCommand(null, type, AMOUNT, CODE, DESCRIPTION, DATE)).withMessage("id");
		assertThatNullPointerException().isThrownBy(
				() -> new UpdateTransactionCommand(id, null, AMOUNT, CODE, DESCRIPTION, DATE)).withMessage("type");
		assertThatNullPointerException().isThrownBy(
				() -> new UpdateTransactionCommand(id, type, null, CODE, DESCRIPTION, DATE)).withMessage("amount");
		assertThatNullPointerException().isThrownBy(
				() -> new UpdateTransactionCommand(id, type, AMOUNT, null, DESCRIPTION, DATE))
				.withMessage("categoryCode");
		assertThatNullPointerException().isThrownBy(
				() -> new UpdateTransactionCommand(id, type, AMOUNT, CODE, null, DATE)).withMessage("description");
		assertThatNullPointerException().isThrownBy(
				() -> new UpdateTransactionCommand(id, type, AMOUNT, CODE, DESCRIPTION, null)).withMessage("date");
	}
}
