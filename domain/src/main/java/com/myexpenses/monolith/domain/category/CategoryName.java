package com.myexpenses.monolith.domain.category;

import com.myexpenses.monolith.domain.exception.InvalidCategoryNameException;
import java.text.Normalizer;
import java.util.Locale;

public record CategoryName(String value) {

    public static final int MAX_LENGTH = 60;

    public CategoryName {
        if (value == null) {
            throw new InvalidCategoryNameException("Category name is required");
        }
        value = value.trim();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidCategoryNameException(
                    "Category name must have between 1 and " + MAX_LENGTH + " characters");
        }
    }

    public String normalized() {
        String lower = value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(decomposed.length());
        char previous = 0;
        for (int i = 0; i < decomposed.length(); i++) {
            char c = decomposed.charAt(i);
            boolean mark = Character.getType(c) == Character.NON_SPACING_MARK
                    || Character.getType(c) == Character.COMBINING_SPACING_MARK
                    || Character.getType(c) == Character.ENCLOSING_MARK;
            if (mark && !(previous == 'n' && c == '\u0303')) {
                continue;
            }
            sb.append(c);
            previous = c;
        }
        return Normalizer.normalize(sb, Normalizer.Form.NFC);
    }

    public boolean sameNameAs(CategoryName other) {
        return other != null && normalized().equals(other.normalized());
    }
}
