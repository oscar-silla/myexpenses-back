package com.myexpenses.monolith.domain.category;

/** Factory de {@link Category}: reconstruye categorias ya existentes desde persistencia. */
public final class CategoryFactory {

    private CategoryFactory() {
    }

    /** Reconstruye una categoria persistida; solo aplica las invariantes del propio {@link Category}. */
    public static Category restore(CategoryKey key, String name, HexColor color, int sortOrder) {
        return new Category(key, name, color, sortOrder);
    }
}
