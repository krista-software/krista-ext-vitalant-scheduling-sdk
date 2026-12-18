package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.EligibilityRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Acceptance criterion 2 from the build request, as one ordered walk-through:
 * R9 for D-1001, then R4 at FS-SCOTTSDALE, then R5, then R5 again with the same key, then R6, then
 * R7, then R4 again.
 */
class AcceptanceWalkthroughTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    @Test
    @DisplayName("The whole Draft-conversation walk-through behaves as the acceptance criteria describe")
    void walkthrough() {
        // 1. R9 — Scottsdale is Maria's recent site and she holds no appointments.
        Outcome<DonorContextResult> context = h.service().getSchedulingContext("D-1001");
        assertEquals(ResultCode.OK, context.code());
        assertEquals("Maria", context.value().donor().firstName());
        assertEquals("es", context.value().donor().preferredLanguage());
        assertEquals(List.of("FS-SCOTTSDALE"),
                context.value().recentSites().stream().map(s -> s.siteId()).toList());
        assertTrue(context.value().upcomingAppointments().isEmpty(), "D-1001 starts with no appointments");
        assertEquals(EligibilityRecord.DEFERRAL_NONE, context.value().lastDonation().deferralFlag());
        assertEquals(PhlebotomyType.WB.code(), context.value().lastDonation().phlebotomyTypeCode(),
                "R9's eligibility is for the donor's own last donation type");

        // 2. R4 — the first whole-blood slot at FS-SCOTTSDALE is 3 days out at 09:00.
        Outcome<List<SlotSnapshot>> slots = h.service().getTimeSlots("FS-SCOTTSDALE", h.today(),
                h.data().horizonEnd(), PhlebotomyType.WB.code());
        assertEquals(ResultCode.OK, slots.code());
        SlotSnapshot target = slots.value().get(0);
        assertEquals(h.today().plusDays(3), target.slotStart().toLocalDate());
        assertEquals(LocalTime.of(9, 0), target.slotStart().toLocalTime());

        // 3. R5 — a new Request Key books it.
        Outcome<AppointmentSnapshot> booked = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                target.slotId(), PhlebotomyType.WB.code(), null, "ACCEPTANCE-KEY");
        assertEquals(ResultCode.OK, booked.code());
        assertEquals(AppointmentRecord.STATUS_BOOKED, booked.value().status());

        // 4. R5 again with the SAME key — DUPLICATE_BOOKING and the same appointment.
        Outcome<AppointmentSnapshot> replay = h.service().bookAppointment("D-1001", "FS-SCOTTSDALE",
                target.slotId(), PhlebotomyType.WB.code(), null, "ACCEPTANCE-KEY");
        assertEquals(ResultCode.DUPLICATE_BOOKING, replay.code());
        assertEquals(booked.value().appointmentId(), replay.value().appointmentId());

        // 5. R6 — the appointment shows up.
        Outcome<List<AppointmentSnapshot>> held = h.service().getDonorAppointments("D-1001");
        assertEquals(ResultCode.OK, held.code());
        assertEquals(1, held.value().size());
        assertEquals(booked.value().appointmentId(), held.value().get(0).appointmentId());

        // ... and so does R9, which is the same data by another route.
        assertEquals(1, h.service().getSchedulingContext("D-1001").value().upcomingAppointments().size());

        // 6. R7 — cancelling it.
        Outcome<AppointmentSnapshot> cancelled =
                h.service().cancelAppointment(booked.value().appointmentId(), "Donor changed their mind");
        assertEquals(ResultCode.OK, cancelled.code());
        assertEquals(AppointmentRecord.STATUS_CANCELLED, cancelled.value().status());

        // 7. R4 — the slot is available again, and R6 is empty again.
        List<SlotSnapshot> after = h.service().getTimeSlots("FS-SCOTTSDALE", h.today(),
                h.data().horizonEnd(), PhlebotomyType.WB.code()).value();
        assertTrue(after.stream().anyMatch(s -> s.slotId().equals(target.slotId())),
                "cancelling must release the slot");
        assertTrue(h.service().getDonorAppointments("D-1001").value().isEmpty());

        // Cancelling twice is NOT_FOUND, not a second cancellation.
        assertEquals(ResultCode.NOT_FOUND,
                h.service().cancelAppointment(booked.value().appointmentId(), null).code());
    }

    @Test
    @DisplayName("Acceptance 3: FS-MESA on a Wednesday has no slots and excludes Wednesdays")
    void mesaOnAWednesday() {
        java.time.LocalDate wednesday = h.today().plusDays(2);
        assertEquals(java.time.DayOfWeek.WEDNESDAY, wednesday.getDayOfWeek());

        assertTrue(h.service().getTimeSlots("FS-MESA", wednesday, wednesday,
                PhlebotomyType.WB.code()).value().isEmpty());
        assertFalse(h.data().site("FS-MESA").isOpenOn(wednesday));
    }

    @Test
    @DisplayName("Acceptance 4: ACME is private, GLENHS is public and offers WB and PR")
    void drivesByCode() {
        assertFalse(h.service().getDonationSiteByCode("ACME", null).value().openToPublic());

        var glenhs = h.service().getDonationSiteByCode("GLENHS", null).value();
        assertTrue(glenhs.openToPublic());
        assertEquals(List.of("WB", "PR"), glenhs.phlebotomyTypesOffered());
        assertEquals("Glendale High School", glenhs.sponsor());
    }

    @Test
    @DisplayName("D-1002 holds the seeded 10:30 platelet appointment about 9 days out")
    void jamesCarterHasAnAppointment() {
        Outcome<List<AppointmentSnapshot>> held = h.service().getDonorAppointments("D-1002");

        assertEquals(ResultCode.OK, held.code());
        assertEquals(1, held.value().size());
        AppointmentSnapshot appointment = held.value().get(0);
        assertEquals("FS-PHOENIX-CENTRAL", appointment.siteId());
        assertEquals(PhlebotomyType.PLT.code(), appointment.phlebotomyTypeCode());
        assertEquals(LocalTime.of(10, 30), appointment.slotStart().toLocalTime());
        assertEquals(h.today().plusDays(9), appointment.slotStart().toLocalDate());

        // ... and that slot reads as full.
        SlotSnapshot slot = h.data().slot(appointment.slotId());
        assertEquals(2, slot.booked());
        assertFalse(slot.available());
    }

    @Test
    @DisplayName("When 9 days out is a Sunday, the seeded appointment moves to the next open day")
    void seededAppointmentSkipsAClosedDay() {
        TestHarness.Harness friday =
                TestHarness.harness(ScenarioSeed.DEFAULT, TestHarness.nextFriday());
        AppointmentSnapshot appointment =
                friday.service().getDonorAppointments("D-1002").value().get(0);

        assertEquals(friday.today().plusDays(10), appointment.slotStart().toLocalDate(),
                "Sunday is skipped, so the appointment lands on the Monday");
        assertEquals(LocalTime.of(10, 30), appointment.slotStart().toLocalTime());
    }
}
