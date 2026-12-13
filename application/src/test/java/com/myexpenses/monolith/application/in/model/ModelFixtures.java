package com.myexpenses.monolith.application.in.model;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.period.DateRange;
import com.myexpenses.monolith.domain.period.PeriodQuery;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;

final class ModelFixtures {

	static final CategoryCode CODE = new CategoryCode("food");
	static final Money AMOUNT = Money.eur(new BigDecimal("12.50"));
	static final Description DESCRIPTION = new Description("Lunch");
	static final LocalDate DATE = LocalDate.of(2026, 12, 1);
	static final PeriodQuery PERIOD = PeriodQuery.ofMonth(YearMonth.of(2026, 12));
	static final DateRange RANGE = DateRange.ofMonth(YearMonth.of(2026, 12));
	static final Category CATEGORY = new Category(new CategoryKey(CODE, TransactionType.EXPENSE), "Food",
			new HexColor("#FF0000"), 1);

	private ModelFixtures() {
	}

	static Transaction transaction() {
		return new Transaction(TransactionId.newId(), TransactionType.EXPENSE, AMOUNT, CODE, DESCRIPTION, DATE,
				Instant.parse("2026-12-01T10:00:00Z"));
	}
}
