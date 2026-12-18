package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.util.Locale;

/**
 * The {@code Scenario Seed} connection field. Seeds let the Phase 2 conversations rehearse their
 * error branches on demand without needing the real SDK to misbehave.
 *
 * <ul>
 *   <li>{@link #DEFAULT} — the canned data set described in the build request.</li>
 *   <li>{@link #SLOT_TAKEN} — the first Book Appointment attempt against any given Slot ID returns
 *       {@code SLOT_TAKEN}; retrying with a different Slot ID succeeds.</li>
 *   <li>{@link #TIMEOUT_BOOK} — Book Appointment sleeps 9 seconds and then books, so the caller can
 *       exercise the "timed out, go and check" path.</li>
 *   <li>{@link #SDK_DOWN} — every request returns {@code UNAVAILABLE}.</li>
 *   <li>{@link #NO_SITES} — Get Donation Sites returns an empty list.</li>
 * </ul>
 *
 * <p>An unrecognised seed value falls back to {@link #DEFAULT} (and is logged), so a typo in Studio
 * degrades to a working demo rather than a broken connection.
 */
public enum ScenarioSeed {

    DEFAULT("default"),
    SLOT_TAKEN("slot-taken"),
    TIMEOUT_BOOK("timeout-book"),
    SDK_DOWN("sdk-down"),
    NO_SITES("no-sites");

    /** How long {@link #TIMEOUT_BOOK} sleeps before booking. */
    public static final long TIMEOUT_BOOK_SLEEP_MILLIS = 9_000L;

    private final String value;

    ScenarioSeed(String value) {
        this.value = value;
    }

    /** The literal value an admin types into the Scenario Seed field. */
    public String value() {
        return value;
    }

    /** Case-insensitive lookup; {@code null} when the value is not a known seed. */
    public static ScenarioSeed fromValue(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT;
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (ScenarioSeed seed : values()) {
            if (seed.value.equals(normalized)) {
                return seed;
            }
        }
        return null;
    }
}
