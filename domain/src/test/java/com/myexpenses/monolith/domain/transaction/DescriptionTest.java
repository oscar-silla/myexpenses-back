package com.myexpenses.monolith.domain.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.myexpenses.monolith.domain.exception.InvalidDescriptionException;
import org.junit.jupiter.api.Test;

class DescriptionTest {

    @Test
    void trimsValue() {
        assertThat(new Description("  Coffee  ").value()).isEqualTo("Coffee");
    }

    @Test
    void acceptsBoundaryLengths() {
        assertThat(new Description("a").value()).hasSize(1);
        assertThat(new Description("a".repeat(60)).value()).hasSize(60);
    }

    @Test
    void lengthIsMeasuredAfterTrim() {
        assertThat(new Description("  " + "a".repeat(60) + "  ").value()).hasSize(60);
    }

    @Test
    void rejectsEmptyAndBlank() {
        assertThatThrownBy(() -> new Description("")).isInstanceOf(InvalidDescriptionException.class);
        assertThatThrownBy(() -> new Description("   ")).isInstanceOf(InvalidDescriptionException.class);
    }

    @Test
    void rejectsTooLong() {
        assertThatThrownBy(() -> new Description("a".repeat(61))).isInstanceOf(InvalidDescriptionException.class);
    }

    @Test
    void rejectsNull() {
        assertThatThrownBy(() -> new Description(null)).isInstanceOf(InvalidDescriptionException.class);
    }
}
