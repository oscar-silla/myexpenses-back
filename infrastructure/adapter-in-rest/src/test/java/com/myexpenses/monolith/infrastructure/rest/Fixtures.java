package com.myexpenses.monolith.infrastructure.rest;

import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.domain.category.Category;
import com.myexpenses.monolith.domain.category.CategoryCatalog;
import com.myexpenses.monolith.domain.category.CategoryCode;
import com.myexpenses.monolith.domain.category.CategoryKey;
import com.myexpenses.monolith.domain.category.HexColor;
import com.myexpenses.monolith.domain.shared.Money;
import com.myexpenses.monolith.domain.transaction.Description;
import com.myexpenses.monolith.domain.transaction.Transaction;
import com.myexpenses.monolith.domain.transaction.TransactionId;
import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Objetos de dominio reales para las respuestas de los input ports mockeados. */
public final class Fixtures {

	public static final UUID TX_ID = UUID.fromString("5f3c2a8e-6d1b-4b7e-9a51-2f0c7d1e9b40");

	private Fixtures() {
	}

	public static Category category(String code, TransactionType type, String name, String color, int order) {
		return new Category(new CategoryKey(new CategoryCode(code), type), name, new HexColor(color), order);
	}

	public static Category groceries() {
		return category("GROCERIES", TransactionType.EXPENSE, "Supermercado", "#22C55E", 1);
	}

	public static Category freelance() {
		return category("FREELANCE", TransactionType.INCOME, "Freelance", "#3B82F6", 2);
	}

	public static Category salary() {
		return category("SALARY", TransactionType.INCOME, "Nomina", "#10B981", 1);
	}

	public static Category rent() {
		return category("RENT", TransactionType.EXPENSE, "Alquiler", "#EF4444", 0);
	}

	/** Catalogo desordenado a proposito para comprobar el orden de salida. */
	public static CategoryCatalog catalog() {
		return new CategoryCatalog(List.of(groceries(), freelance(), rent(), salary()));
	}

	public static Transaction transaction(TransactionType type, String amount, Category category, LocalDate date,
			Instant createdAt) {
		return new Transaction(new TransactionId(TX_ID), type, Money.eur(new BigDecimal(amount)),
				category.key().code(), new Description("Compra Mercadona"), date, createdAt);
	}

	public static TransactionView expenseView() {
		return new TransactionView(transaction(TransactionType.EXPENSE, "142.30", groceries(),
				LocalDate.of(2026, 12, 11), Instant.parse("2026-12-11T10:15:30Z")), groceries());
	}

	public static TransactionView incomeView() {
		return new TransactionView(transaction(TransactionType.INCOME, "620.00", freelance(),
				LocalDate.of(2026, 12, 10), Instant.parse("2026-12-10T08:00:00Z")), freelance());
	}
}
