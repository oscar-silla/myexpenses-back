package com.myexpenses.monolith.application.in.usecase;

import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import com.myexpenses.monolith.domain.shared.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

final class UseCaseFixtures {

	static final ZoneId MADRID = ZoneId.of("Europe/Madrid");
	static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), MADRID);

	private UseCaseFixtures() {
	}

	static CategoryCode code(String value) {
		return new CategoryCode(value);
	}

	static Money eur(String value) {
		return Money.eur(new BigDecimal(value));
	}

	private static Category cat(String code, TransactionType type, String name, int order) {
		return new Category(new CategoryKey(new CategoryCode(code), type), name, new HexColor("#112233"), order);
	}

	static List<Category> seed() {
		return List.of(
				cat("SALARY", TransactionType.INCOME, "Salary", 1),
				cat("FREELANCE", TransactionType.INCOME, "Freelance", 2),
				cat("INVESTMENTS", TransactionType.INCOME, "Investments", 3),
				cat("HOUSING", TransactionType.EXPENSE, "Housing", 1),
				cat("GROCERIES", TransactionType.EXPENSE, "Groceries", 2),
				cat("LEISURE", TransactionType.EXPENSE, "Leisure", 3),
				cat("TRANSPORT", TransactionType.EXPENSE, "Transport", 4),
				cat("UTILITIES", TransactionType.EXPENSE, "Utilities", 5));
	}

	static CategoryCatalog catalog() {
		return new CategoryCatalog(seed());
	}
}
