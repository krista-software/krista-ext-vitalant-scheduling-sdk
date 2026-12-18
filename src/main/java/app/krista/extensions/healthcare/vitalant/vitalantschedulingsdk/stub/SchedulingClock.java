package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * The single time reference for the whole stub.
 *
 * <p>Every canned site in the data set is in Arizona, so the data set is anchored to
 * {@code America/Phoenix} rather than the container's default zone. That keeps "3 days out at 09:00"
 * meaning 09:00 local to the donation centre no matter where the Krista appliance runs, and makes the
 * unit tests deterministic.
 */
public final class SchedulingClock {

    /** Arizona — the zone every canned donation site sits in. */
    public static final ZoneId ZONE = ZoneId.of("America/Phoenix");

    /** How many days of schedule the stub generates, starting today (inclusive). */
    public static final int HORIZON_DAYS = 21;

    private SchedulingClock() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE);
    }

    /** Last day of the generated horizon — {@code today + HORIZON_DAYS - 1}. */
    public static LocalDate horizonEnd(LocalDate today) {
        return today.plusDays(HORIZON_DAYS - 1L);
    }

    /** Krista {@code @Field.Date} input (epoch millis) to a local date; {@code null} in, {@code null} out. */
    public static LocalDate toLocalDate(Long epochMillis) {
        return epochMillis == null ? null : Instant.ofEpochMilli(epochMillis).atZone(ZONE).toLocalDate();
    }

    /** Local date to epoch millis at start of day — the form Krista {@code Date} outputs use. */
    public static Long toEpochMillis(LocalDate date) {
        return date == null ? null : date.atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

    /** Local date-time to epoch millis — the form Krista date/time outputs use. */
    public static Long toEpochMillis(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.atZone(ZONE).toInstant().toEpochMilli();
    }
}
