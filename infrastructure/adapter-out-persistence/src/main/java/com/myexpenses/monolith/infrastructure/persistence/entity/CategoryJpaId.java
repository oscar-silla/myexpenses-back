package com.myexpenses.monolith.infrastructure.persistence.entity;

import com.myexpenses.monolith.domain.transaction.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.io.Serializable;

@Embeddable
public record CategoryJpaId(
        @Column(name = "code", nullable = false, length = 32) String code,
        @Enumerated(EnumType.STRING) @Column(name = "type", nullable = false, length = 16) TransactionType type)
        implements Serializable {
}
