package com.myexpenses.monolith.infrastructure.persistence.repository;

import java.math.BigDecimal;

public record CategoryTotalRow(String categoryCode, BigDecimal total) {
}
