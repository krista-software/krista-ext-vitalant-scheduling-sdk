package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.util.List;
import java.util.Locale;

/**
 * The phlebotomy (donation) types the stub supports, with the deferral interval that drives
 * {@code Get Eligibility}.
 *
 * <p>The code set is exactly {@code WB}, {@code PLT}, {@code PLS}, {@code PR} — confirmed by the
 * build request's author. "Types offered = all" on a fixed donation site means these four.
 *
 * <p>Eligibility date = last donation date + {@link #intervalDays()}:
 * WB +56, PLT +7, PLS +28, PR +112.
 */
public enum PhlebotomyType {

    /** Whole blood. */
    WB("Whole Blood", 56),
    /** Platelets (apheresis). */
    PLT("Platelets", 7),
    /** Plasma. */
    PLS("Plasma", 28),
    /** Power Red / double red cells. */
    PR("Power Red", 112);

    private final String displayName;
    private final int intervalDays;

    PhlebotomyType(String displayName, int intervalDays) {
        this.displayName = displayName;
        this.intervalDays = intervalDays;
    }

    /** The code as the conversations and the canned data use it (equal to {@link #name()}). */
    public String code() {
        return name();
    }

    public String displayName() {
        return displayName;
    }

    /** Days that must elapse after a donation of this type before the donor is eligible again. */
    public int intervalDays() {
        return intervalDays;
    }

    /** Every supported code, in a stable order. */
    public static List<String> allCodes() {
        return List.of(WB.code(), PLT.code(), PLS.code(), PR.code());
    }

    /** Case-insensitive lookup; {@code null} when the code is unknown or blank. */
    public static PhlebotomyType fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        for (PhlebotomyType type : values()) {
            if (type.name().equals(normalized)) {
                return type;
            }
        }
        return null;
    }
}
