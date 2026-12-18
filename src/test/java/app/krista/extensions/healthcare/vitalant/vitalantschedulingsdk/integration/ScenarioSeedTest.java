package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.VitalantSchedulingSdkAttributes;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Scenario Seeds, and the Mode = sdk short-circuit. */
class ScenarioSeedTest {

    private List<SlotSnapshot> wholeBloodSlots(TestHarness.Harness h) {
        return h.service().getTimeSlots("FS-SCOTTSDALE", h.today(), h.data().horizonEnd(),
                PhlebotomyType.WB.code()).value();
    }

    @Test
    @DisplayName("Mode = sdk answers UNAVAILABLE on every request, saying why")
    void sdkModeIsUnavailable() {
        TestHarness.Harness h = TestHarness.harness(ScenarioSeed.DEFAULT, TestHarness.nextMonday(),
                VitalantSchedulingSdkAttributes.MODE_SDK);

        assertEquals(ResultCode.UNAVAILABLE, h.service().getEligibility("D-1001", "WB").code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getRecentDonationSites("D-1001").code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getDonorAppointments("D-1002").code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getSchedulingContext("D-1001").code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getDonationSiteByCode("GLENHS", null).code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().cancelAppointment("APPT-SEED-1002", null).code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getTimeSlots("FS-TEMPE", h.today(),
                h.today(), PhlebotomyType.WB.code()).code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getDonationSites(h.today(), h.today(),
                null, null, null, null, null, null, null, null, null).code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                "any", "WB", null, "K").code());

        Outcome<?> outcome = h.service().describeConnection();
        assertEquals(ResultCode.UNAVAILABLE, outcome.code());
        assertTrue(outcome.message().contains("not yet wired up"), outcome.message());
    }

    @Test
    @DisplayName("Scenario Seed 'sdk-down' answers UNAVAILABLE on every request")
    void sdkDownSeed() {
        TestHarness.Harness h = TestHarness.harness(ScenarioSeed.SDK_DOWN, TestHarness.nextMonday());

        assertEquals(ResultCode.UNAVAILABLE, h.service().getEligibility("D-1001", "WB").code());
        assertEquals(ResultCode.UNAVAILABLE, h.service().getSchedulingContext("D-1001").code());
        assertTrue(h.service().getEligibility("D-1001", "WB").message().contains("sdk-down"));
    }

    @Test
    @DisplayName("Scenario Seed 'slot-taken': the first slot tried is taken, the next one books")
    void slotTakenSeed() {
        TestHarness.Harness h = TestHarness.harness(ScenarioSeed.SLOT_TAKEN, TestHarness.nextMonday());
        List<SlotSnapshot> slots = wholeBloodSlots(h);
        SlotSnapshot first = slots.get(0);
        SlotSnapshot second = slots.get(1);

        Outcome<AppointmentSnapshot> attempt = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                first.slotId(), PhlebotomyType.WB.code(), null, "KEY-1");
        assertEquals(ResultCode.SLOT_TAKEN, attempt.code());
        assertTrue(attempt.message().contains("slot-taken"), attempt.message());

        Outcome<AppointmentSnapshot> retrySameSlot = h.service().bookAppointment("D-1001",
                "FS-SCOTTSDALE", first.slotId(), PhlebotomyType.WB.code(), null, "KEY-2");
        assertEquals(ResultCode.SLOT_TAKEN, retrySameSlot.code(),
                "that slot really is taken, so retrying it keeps failing");

        Outcome<AppointmentSnapshot> nextSlot = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                second.slotId(), PhlebotomyType.WB.code(), null, "KEY-3");
        assertEquals(ResultCode.OK, nextSlot.code(), "the next slot offered must book normally");
        assertNotEquals(first.slotId(), nextSlot.value().slotId());
    }

    @Test
    @DisplayName("Scenario Seed 'timeout-book' sleeps about 9 seconds and then books")
    void timeoutBookSeed() {
        TestHarness.Harness h = TestHarness.harness(ScenarioSeed.TIMEOUT_BOOK, TestHarness.nextMonday());
        SlotSnapshot slot = wholeBloodSlots(h).get(0);

        long started = System.currentTimeMillis();
        Outcome<AppointmentSnapshot> outcome = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "KEY-SLOW");
        long elapsed = System.currentTimeMillis() - started;

        assertTrue(elapsed >= ScenarioSeed.TIMEOUT_BOOK_SLEEP_MILLIS,
                "expected at least a 9s delay, took " + elapsed + "ms");
        assertEquals(ResultCode.OK, outcome.code(), "it is slow, but it does book");
        assertEquals(1, h.service().getDonorAppointments("D-1001").value().size(),
                "the conversation that times out and then checks must find the appointment");
    }

    @Test
    @DisplayName("Every other request stays fast under 'timeout-book'")
    void timeoutBookOnlyAffectsBooking() {
        TestHarness.Harness h = TestHarness.harness(ScenarioSeed.TIMEOUT_BOOK, TestHarness.nextMonday());

        long started = System.currentTimeMillis();
        h.service().getEligibility("D-1001", "WB");
        h.service().getSchedulingContext("D-1001");
        long elapsed = System.currentTimeMillis() - started;

        assertTrue(elapsed < 1_000, "only Book Appointment is slowed down, took " + elapsed + "ms");
    }

    @Test
    @DisplayName("An unrecognised seed degrades to 'default' rather than breaking the connection")
    void unknownSeedFallsBackToDefault() {
        VitalantSchedulingSdkAttributes attributes = new VitalantSchedulingSdkAttributes(
                java.util.Map.of(VitalantSchedulingSdkAttributes.SCENARIO_SEED, "not-a-real-seed"));

        org.junit.jupiter.api.Assertions.assertNull(attributes.resolveScenarioSeed(),
                "validateAttributes uses this to reject the value at save time");
        assertEquals(ScenarioSeed.DEFAULT, attributes.effectiveScenarioSeed(),
                "but at runtime an unknown seed must not break the connection");
    }
}
