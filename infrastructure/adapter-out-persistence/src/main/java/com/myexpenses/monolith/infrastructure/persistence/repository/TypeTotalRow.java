package com.myexpenses.monolith.infrastructure.persistence.repository;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;

public record TypeTotalRow(TransactionType type, BigDecimal total) {
}
