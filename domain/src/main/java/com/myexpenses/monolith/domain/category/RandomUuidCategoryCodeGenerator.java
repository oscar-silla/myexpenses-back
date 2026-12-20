package com.myexpenses.monolith.domain.category;

import java.util.UUID;

public final class RandomUuidCategoryCodeGenerator implements CategoryCodeGenerator {

    @Override
    public CategoryCode generate() {
        return new CategoryCode(UUID.randomUUID().toString().replace("-", ""));
    }
}
