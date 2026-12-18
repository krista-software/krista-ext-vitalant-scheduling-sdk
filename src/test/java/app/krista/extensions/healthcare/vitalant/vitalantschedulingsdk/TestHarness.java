package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingData;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.StubDataFactory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds a {@link SchedulingService} over one fixed data set, with no Krista runtime involved.
 *
 * <p>Anchor dates are expressed as "the next Monday", "the next Thursday" and so on rather than as
 * literal dates. That keeps every day-of-week assertion (Sundays closed, FS-MESA closed Wednesdays,
 * "3 days out lands on a Sunday") true no matter when the suite runs, and keeps the seeded
 * appointments in the future relative to the real wall clock.
 */
public final class TestHarness {

    private TestHarness() {
    }

    /** A service plus the exact data set it is reading, so a test can assert on both. */
    public record Harness(SchedulingService service, SchedulingData data, LocalDate today) {
    }

    public static Harness harness(ScenarioSeed seed, LocalDate today) {
        return harness(seed, today, VitalantSchedulingSdkAttributes.MODE_STUB);
    }

    public static Harness harness(ScenarioSeed seed, LocalDate today, String mode) {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put(VitalantSchedulingSdkAttributes.MODE, mode);
        raw.put(VitalantSchedulingSdkAttributes.SCENARIO_SEED, seed.value());
        VitalantSchedulingSdkAttributes attributes = new VitalantSchedulingSdkAttributes(raw);
        SchedulingData data = StubDataFactory.build(seed, today);
        return new Harness(new SchedulingService(attributes, () -> data), data, today);
    }

    /** The default-seed harness anchored on the next Monday — the everyday case. */
    public static Harness defaultHarness() {
        return harness(ScenarioSeed.DEFAULT, nextMonday());
    }

    public static LocalDate nextMonday() {
        return next(DayOfWeek.MONDAY);
    }

    /** From a Thursday, "3 days out" lands on a Sunday — FS-SCOTTSDALE is closed. */
    public static LocalDate nextThursday() {
        return next(DayOfWeek.THURSDAY);
    }

    /** From a Friday, "9 days out" lands on a Sunday — FS-PHOENIX-CENTRAL is closed. */
    public static LocalDate nextFriday() {
        return next(DayOfWeek.FRIDAY);
    }

    public static LocalDate next(DayOfWeek day) {
        return LocalDate.now(SchedulingClock.ZONE).with(TemporalAdjusters.next(day));
    }
}
