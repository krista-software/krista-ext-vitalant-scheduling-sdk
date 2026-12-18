package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support;

/**
 * Fail-fast input validation.
 *
 * <p>This is for inputs Krista already marks {@code required = true} — if one still arrives blank,
 * something is wrong upstream and an {@link IllegalArgumentException} naming the field is the right
 * answer. Validation that is part of the business contract (a reversed date range, an unknown
 * phlebotomy code) is NOT done here: those come back as an {@code INVALID_INPUT} Result Code from
 * the service layer, because the conversations are written to branch on them.
 */
public final class Validation {

    private Validation() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static String requireNonBlank(String value, String field) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(field + " is required. Please provide a value for " + field + ".");
        }
        return value.trim();
    }

    public static Long requireNonNull(Long value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required. Please provide a value for " + field + ".");
        }
        return value;
    }
}
