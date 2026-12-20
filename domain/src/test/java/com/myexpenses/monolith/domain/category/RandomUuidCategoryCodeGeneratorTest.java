package com.myexpenses.monolith.domain.category;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RandomUuidCategoryCodeGeneratorTest {

    private final CategoryCodeGenerator generator = new RandomUuidCategoryCodeGenerator();

    @Test
    void generatesThirtyTwoLowercaseHexCharactersWithoutHyphens() {
        for (int i = 0; i < 100; i++) {
            assertThat(generator.generate().value()).hasSize(32).matches("[0-9a-f]{32}").doesNotContain("-");
        }
    }

    @Test
    void doesNotRepeatCodes() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            assertThat(seen.add(generator.generate().value())).isTrue();
        }
    }
}
