package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

/**
 * What the service layer hands back to an Area: a {@link ResultCode}, a human-readable message, and
 * the payload when there is one.
 *
 * <p>Modelling the non-OK cases as values rather than exceptions is deliberate — it is what lets a
 * catalog request return {@code NOT_FOUND} as a normal response the conversation can branch on.
 *
 * @param <T> the payload type
 */
public record Outcome<T>(String code, String message, T value) {

    public boolean isOk() {
        return ResultCode.OK.equals(code);
    }

    public static <T> Outcome<T> ok(T value) {
        return new Outcome<>(ResultCode.OK, "OK", value);
    }

    public static <T> Outcome<T> ok(T value, String message) {
        return new Outcome<>(ResultCode.OK, message, value);
    }

    public static <T> Outcome<T> of(String code, String message) {
        return new Outcome<>(code, message, null);
    }

    public static <T> Outcome<T> of(String code, String message, T value) {
        return new Outcome<>(code, message, value);
    }

    public static <T> Outcome<T> notFound(String message) {
        return new Outcome<>(ResultCode.NOT_FOUND, message, null);
    }

    public static <T> Outcome<T> invalidInput(String message) {
        return new Outcome<>(ResultCode.INVALID_INPUT, message, null);
    }

    public static <T> Outcome<T> unavailable(String message) {
        return new Outcome<>(ResultCode.UNAVAILABLE, message, null);
    }
}
