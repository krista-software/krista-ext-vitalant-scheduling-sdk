package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** R4 — range filtering, horizon clamping, availability, and the hand-placed FS-TEMPE exceptions. */
class GetTimeSlotsTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    @Test
    @DisplayName("Returns every open slot across the whole range, not just the first day")
    void coversTheWholeRange() {
        LocalDate from = h.today();
        LocalDate to = h.today().plusDays(4);

        Outcome<List<SlotSnapshot>> outcome =
                h.service().getTimeSlots("FS-TEMPE", from, to, PhlebotomyType.PLT.code());

        assertTrue(outcome.isOk());
        List<SlotSnapshot> slots = outcome.value();
        assertFalse(slots.isEmpty());

        long distinctDays = slots.stream().map(s -> s.slotStart().toLocalDate()).distinct().count();
        assertTrue(distinctDays >= 4, "expected slots on at least 4 distinct days, got " + distinctDays);

        for (SlotSnapshot slot : slots) {
            LocalDate day = slot.slotStart().toLocalDate();
            assertFalse(day.isBefore(from), slot.slotId() + " is before Date From");
            assertFalse(day.isAfter(to), slot.slotId() + " is after Date To");
        }
    }

    @Test
    @DisplayName("Only slots with Available = true come back")
    void onlyAvailableSlots() {
        Outcome<List<SlotSnapshot>> outcome = h.service().getTimeSlots(
                "FS-TEMPE", h.today(), h.today().plusDays(2), PhlebotomyType.WB.code());

        for (SlotSnapshot slot : outcome.value()) {
            assertTrue(slot.available(), slot.slotId() + " should not be returned when it is full");
            assertTrue(slot.booked() < slot.capacity());
        }
    }

    @Test
    @DisplayName("Slots are 15 minutes long, from 07:00 to 18:45, with capacity 2")
    void slotGridShape() {
        LocalDate day = h.today();
        List<SlotSnapshot> slots = h.data().slots("FS-SCOTTSDALE", PhlebotomyType.PLT.code(), day, day, false);

        assertEquals(48, slots.size(), "07:00 to 18:45 inclusive, every 15 minutes");
        assertEquals(LocalTime.of(7, 0), slots.get(0).slotStart().toLocalTime());
        assertEquals(LocalTime.of(18, 45), slots.get(slots.size() - 1).slotStart().toLocalTime());
        assertEquals(LocalTime.of(19, 0), slots.get(slots.size() - 1).slotEnd().toLocalTime());
        slots.forEach(s -> assertEquals(2, s.capacity()));
    }

    @Test
    @DisplayName("FS-SCOTTSDALE's first open whole-blood slot is 3 days out at 09:00")
    void scottsdaleFirstFreeSlot() {
        Outcome<List<SlotSnapshot>> outcome = h.service().getTimeSlots(
                "FS-SCOTTSDALE", h.today(), h.data().horizonEnd(), PhlebotomyType.WB.code());

        SlotSnapshot first = outcome.value().get(0);
        assertEquals(h.today().plusDays(3), first.slotStart().toLocalDate());
        assertEquals(LocalTime.of(9, 0), first.slotStart().toLocalTime());
    }

    @Test
    @DisplayName("When 3 days out is a Sunday the first open slot moves to the next open day")
    void scottsdaleFirstFreeSlotSkipsAClosedDay() {
        // Anchoring on a Thursday makes "3 days out" a Sunday, when FS-SCOTTSDALE is shut.
        TestHarness.Harness thursday =
                TestHarness.harness(ScenarioSeed.DEFAULT, TestHarness.nextThursday());

        Outcome<List<SlotSnapshot>> outcome = thursday.service().getTimeSlots("FS-SCOTTSDALE",
                thursday.today(), thursday.data().horizonEnd(), PhlebotomyType.WB.code());

        SlotSnapshot first = outcome.value().get(0);
        assertEquals(thursday.today().plusDays(4), first.slotStart().toLocalDate(),
                "Sunday is skipped, so the first free slot is the Monday");
        assertEquals(LocalTime.of(9, 0), first.slotStart().toLocalTime());
    }

    @Test
    @DisplayName("FS-TEMPE is fully booked tomorrow between 10:00 and 12:00")
    void tempeMiddayIsFullTomorrow() {
        LocalDate tomorrow = h.today().plusDays(1);
        Outcome<List<SlotSnapshot>> outcome =
                h.service().getTimeSlots("FS-TEMPE", tomorrow, tomorrow, PhlebotomyType.WB.code());

        boolean anyBetweenTenAndTwelve = outcome.value().stream()
                .map(s -> s.slotStart().toLocalTime())
                .anyMatch(t -> !t.isBefore(LocalTime.of(10, 0)) && t.isBefore(LocalTime.of(12, 0)));
        assertFalse(anyBetweenTenAndTwelve, "10:00-12:00 should be fully booked tomorrow at FS-TEMPE");

        boolean morningStillOpen = outcome.value().stream()
                .anyMatch(s -> s.slotStart().toLocalTime().isBefore(LocalTime.of(10, 0)));
        boolean afternoonStillOpen = outcome.value().stream()
                .anyMatch(s -> !s.slotStart().toLocalTime().isBefore(LocalTime.of(12, 0)));
        assertTrue(morningStillOpen, "the AM alternative must still be offerable");
        assertTrue(afternoonStillOpen, "the PM alternative must still be offerable");
    }

    @Test
    @DisplayName("FS-TEMPE's 15:00-17:00 slots read as High utilisation")
    void tempeAfternoonReadsBusy() {
        LocalDate day = h.today();
        List<SlotSnapshot> slots = h.data().slots("FS-TEMPE", PhlebotomyType.WB.code(), day, day, true);

        for (SlotSnapshot slot : slots) {
            LocalTime at = slot.slotStart().toLocalTime();
            boolean inBusyWindow = !at.isBefore(LocalTime.of(15, 0)) && at.isBefore(LocalTime.of(17, 0));
            if (inBusyWindow) {
                assertEquals(SlotRecord.UTILISATION_HIGH, slot.utilisationFlag(), "at " + at);
            } else {
                assertEquals(SlotRecord.UTILISATION_LOW, slot.utilisationFlag(), "at " + at);
            }
        }
    }

    @Test
    @DisplayName("A range past the 21-day horizon is clamped silently and still returns OK")
    void rangeBeyondHorizonIsClamped() {
        Outcome<List<SlotSnapshot>> outcome = h.service().getTimeSlots(
                "FS-TEMPE", h.today(), h.today().plusDays(60), PhlebotomyType.WB.code());

        assertTrue(outcome.isOk());
        assertEquals(ResultCode.OK, outcome.code());
        assertTrue(outcome.message().contains("clamped"),
                "the Result Message should say the range was clamped: " + outcome.message());
        for (SlotSnapshot slot : outcome.value()) {
            assertFalse(slot.slotStart().toLocalDate().isAfter(h.data().horizonEnd()));
        }
    }

    @Test
    @DisplayName("A range entirely outside the horizon is OK with an empty list")
    void rangeEntirelyOutsideHorizon() {
        Outcome<List<SlotSnapshot>> outcome = h.service().getTimeSlots("FS-TEMPE",
                h.today().plusDays(90), h.today().plusDays(100), PhlebotomyType.WB.code());

        assertTrue(outcome.isOk());
        assertTrue(outcome.value().isEmpty());
    }

    @Test
    @DisplayName("Unknown site is NOT_FOUND; reversed dates are INVALID_INPUT; unknown type is INVALID_INPUT")
    void errorCodes() {
        assertEquals(ResultCode.NOT_FOUND, h.service().getTimeSlots(
                "FS-NOWHERE", h.today(), h.today(), PhlebotomyType.WB.code()).code());

        assertEquals(ResultCode.INVALID_INPUT, h.service().getTimeSlots(
                "FS-TEMPE", h.today().plusDays(3), h.today(), PhlebotomyType.WB.code()).code());

        assertEquals(ResultCode.INVALID_INPUT, h.service().getTimeSlots(
                "FS-TEMPE", h.today(), h.today(), "XYZ").code());
    }

    @Test
    @DisplayName("A type the site does not offer is OK with an empty list and an explanation")
    void typeNotOfferedIsEmptyNotAnError() {
        Outcome<List<SlotSnapshot>> outcome = h.service().getTimeSlots(
                "FS-GLENDALE", h.today(), h.today().plusDays(5), PhlebotomyType.PLT.code());

        assertTrue(outcome.isOk());
        assertTrue(outcome.value().isEmpty());
        assertTrue(outcome.message().contains("does not offer"));
    }

    @Test
    @DisplayName("Slot IDs are stable and readable")
    void slotIdsAreReadable() {
        List<SlotSnapshot> slots = h.data().slots("FS-TEMPE", PhlebotomyType.WB.code(),
                h.today(), h.today(), false);
        String expected = "SL-FS-TEMPE-"
                + h.today().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"))
                + "-0700-WB";
        assertEquals(expected, slots.get(0).slotId());
        assertSame(SchedulingClock.ZONE, SchedulingClock.ZONE);
    }
}
