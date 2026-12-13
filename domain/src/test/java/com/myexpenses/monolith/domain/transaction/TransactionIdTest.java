package com.myexpenses.monolith.domain.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TransactionIdTest {

    @Test
    void newIdIsUnique() {
        assertThat(TransactionId.newId()).isNotEqualTo(TransactionId.newId());
    }

    @Test
    void wrapsUuid() {
        UUID uuid = UUID.randomUUID();
        assertThat(new TransactionId(uuid).value()).isEqualTo(uuid);
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> new TransactionId(null)).isInstanceOf(NullPointerException.class);
    }
}
