package com.myexpenses.monolith.infrastructure.persistence.repository;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import java.math.BigDecimal;

public record CategoryActivityRow(
        String code,
        TransactionType type,
        String name,
        String color,
        short sortOrder,
        long transactionCount,
        BigDecimal total) {
}
