package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

/**
 * The {@code Result Code} every catalog request returns alongside its payload.
 *
 * <p>The conversations branch on this value rather than on a thrown exception, so a "not found" or
 * "slot taken" is an ordinary successful response carrying a non-OK code — not a failure. Only a
 * genuine transport failure throws, and that is mapped to {@link #UNAVAILABLE}.
 */
public final class ResultCode {

    /** The request did what was asked. */
    public static final String OK = "OK";
    /** The donor, site, slot or appointment does not exist. */
    public static final String NOT_FOUND = "NOT_FOUND";
    /** The inputs are individually present but do not make sense together. */
    public static final String INVALID_INPUT = "INVALID_INPUT";
    /** The downstream call did not answer in time. */
    public static final String TIMEOUT = "TIMEOUT";
    /** The scheduling back end cannot be reached right now. */
    public static final String UNAVAILABLE = "UNAVAILABLE";
    /** Someone else has the last seat in that slot. */
    public static final String SLOT_TAKEN = "SLOT_TAKEN";
    /** This Request Key has already booked an appointment; the same one is returned. */
    public static final String DUPLICATE_BOOKING = "DUPLICATE_BOOKING";
    /** The donor cannot be scheduled for that slot (deferred, or not yet eligible). */
    public static final String NOT_SCHEDULABLE = "NOT_SCHEDULABLE";

    private ResultCode() {
    }
}
