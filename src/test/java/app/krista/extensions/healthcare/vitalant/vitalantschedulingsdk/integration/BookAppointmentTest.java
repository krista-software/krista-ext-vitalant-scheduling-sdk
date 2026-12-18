package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** R5 — the idempotency contract, capacity, eligibility gating, and thread safety. */
class BookAppointmentTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    private SlotSnapshot firstFreeScottsdaleWholeBloodSlot() {
        List<SlotSnapshot> slots = h.service().getTimeSlots("FS-SCOTTSDALE", h.today(),
                h.data().horizonEnd(), PhlebotomyType.WB.code()).value();
        return slots.get(0);
    }

    @Test
    @DisplayName("A new Request Key books the slot")
    void happyPath() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();

        Outcome<AppointmentSnapshot> outcome = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "REQ-1");

        assertEquals(ResultCode.OK, outcome.code());
        AppointmentSnapshot appointment = outcome.value();
        assertEquals(AppointmentRecord.STATUS_BOOKED, appointment.status());
        assertEquals("D-1001", appointment.donorId());
        assertEquals("FS-SCOTTSDALE", appointment.siteId());
        assertEquals(slot.slotId(), appointment.slotId());
        assertEquals(SchedulingService.DEFAULT_BOOKING_SOURCE, appointment.bookingSource(),
                "Booking Source should default to 'Krista Voice'");
        assertNotNull(appointment.confirmationId());
    }

    @Test
    @DisplayName("IDEMPOTENCY: replaying the same Request Key returns the same appointment, books nothing")
    void sameRequestKeyIsIdempotent() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();

        Outcome<AppointmentSnapshot> first = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), "Krista Voice", "REQ-IDEMPOTENT");
        Outcome<AppointmentSnapshot> replay = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), "Krista Voice", "REQ-IDEMPOTENT");

        assertEquals(ResultCode.OK, first.code());
        assertEquals(ResultCode.DUPLICATE_BOOKING, replay.code());
        assertEquals(first.value().appointmentId(), replay.value().appointmentId(),
                "the replay must return the SAME appointment");
        assertEquals(first.value().confirmationId(), replay.value().confirmationId());

        List<AppointmentSnapshot> held = h.service().getDonorAppointments("D-1001").value();
        assertEquals(1, held.size(), "a replay must not create a second booking");
    }

    @Test
    @DisplayName("A different Request Key on a full slot returns SLOT_TAKEN")
    void differentKeyOnFullSlotIsSlotTaken() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();

        // Capacity is 2, so fill both seats. D-1001 is the one canned donor eligible to give whole
        // blood inside the horizon, so the seats are taken with two distinct Request Keys rather
        // than two distinct donors.
        assertEquals(ResultCode.OK, h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "KEY-A").code());
        assertEquals(ResultCode.OK, h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "KEY-B").code());

        Outcome<AppointmentSnapshot> third = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "KEY-C");
        assertEquals(ResultCode.SLOT_TAKEN, third.code());
        assertNull(third.value());
    }

    @Test
    @DisplayName("A booked-out slot disappears from the next Get Time Slots call")
    void bookedSlotLeavesTheAvailableList() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();
        h.service().bookAppointment("D-1001", "FS-SCOTTSDALE", slot.slotId(),
                PhlebotomyType.WB.code(), null, "KEY-1");
        h.service().bookAppointment("D-1001", "FS-SCOTTSDALE", slot.slotId(),
                PhlebotomyType.WB.code(), null, "KEY-2");

        List<SlotSnapshot> after = h.service().getTimeSlots("FS-SCOTTSDALE", h.today(),
                h.data().horizonEnd(), PhlebotomyType.WB.code()).value();

        assertTrue(after.stream().noneMatch(s -> s.slotId().equals(slot.slotId())),
                "a full slot must not be offered again");
    }

    @Test
    @DisplayName("A clinically deferred donor cannot be scheduled")
    void clinicalDeferralIsNotSchedulable() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();

        Outcome<AppointmentSnapshot> outcome = h.service().bookAppointment("D-1004", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "KEY-CLINICAL");

        assertEquals(ResultCode.NOT_SCHEDULABLE, outcome.code());
        assertTrue(outcome.message().contains("clinical"),
                "the message should explain why: " + outcome.message());
    }

    @Test
    @DisplayName("A donor whose eligibility date is past the horizon cannot be scheduled")
    void notYetEligibleIsNotSchedulable() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();

        Outcome<AppointmentSnapshot> outcome = h.service().bookAppointment("D-1003", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "KEY-TOO-EARLY");

        assertEquals(ResultCode.NOT_SCHEDULABLE, outcome.code());
        assertTrue(outcome.message().contains("not eligible"), outcome.message());
    }

    @Test
    @DisplayName("Unknown donor, site, slot or mismatched type is NOT_FOUND")
    void notFoundCases() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();

        assertEquals(ResultCode.NOT_FOUND, h.service().bookAppointment("D-9999", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "K1").code());
        assertEquals(ResultCode.NOT_FOUND, h.service().bookAppointment("D-1001", "FS-NOWHERE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "K2").code());
        assertEquals(ResultCode.NOT_FOUND, h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                "SL-DOES-NOT-EXIST", PhlebotomyType.WB.code(), null, "K3").code());
        assertEquals(ResultCode.NOT_FOUND, h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.PLT.code(), null, "K4").code(),
                "the slot is a whole-blood slot, so a platelet booking does not match it");
        assertEquals(ResultCode.NOT_FOUND, h.service().bookAppointment("D-1001", "FS-TEMPE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "K5").code(),
                "the slot belongs to FS-SCOTTSDALE, not FS-TEMPE");
    }

    @Test
    @DisplayName("Two threads racing for the last seat produce exactly one booking")
    void concurrentBookingIsSafe() throws Exception {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();
        // Take one of the two seats so exactly one remains.
        assertEquals(ResultCode.OK, h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), null, "SEAT-1").code());

        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicReference<String> codeA = new AtomicReference<>();
        AtomicReference<String> codeB = new AtomicReference<>();

        Runnable raceA = racer(start, done, slot.slotId(), "D-1001", "RACE-A", codeA);
        Runnable raceB = racer(start, done, slot.slotId(), "D-1001", "RACE-B", codeB);
        new Thread(raceA, "race-a").start();
        new Thread(raceB, "race-b").start();

        start.countDown();
        assertTrue(done.await(10, TimeUnit.SECONDS), "both booking threads should finish");

        List<String> codes = List.of(codeA.get(), codeB.get());
        assertEquals(1, codes.stream().filter(ResultCode.OK::equals).count(),
                "exactly one thread should win the last seat, got " + codes);
        assertEquals(1, codes.stream().filter(ResultCode.SLOT_TAKEN::equals).count(),
                "the loser should get SLOT_TAKEN, got " + codes);
    }

    private Runnable racer(CountDownLatch start, CountDownLatch done, String slotId, String donorId,
                           String requestKey, AtomicReference<String> sink) {
        return () -> {
            try {
                start.await();
                sink.set(h.service().bookAppointment(donorId, "FS-SCOTTSDALE", slotId,
                        PhlebotomyType.WB.code(), null, requestKey).code());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        };
    }

    @Test
    @DisplayName("Booking Source is kept when the caller supplies one")
    void bookingSourceIsHonoured() {
        SlotSnapshot slot = firstFreeScottsdaleWholeBloodSlot();
        Outcome<AppointmentSnapshot> outcome = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                slot.slotId(), PhlebotomyType.WB.code(), "Donor Portal", "KEY-SOURCE");

        assertEquals("Donor Portal", outcome.value().bookingSource());
        assertFalse(SchedulingService.DEFAULT_BOOKING_SOURCE.equals(outcome.value().bookingSource()));
    }
}
