package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.Outcome;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The closed-day rules the build request calls out by name: every fixed centre is closed on Sundays,
 * and FS-MESA is also closed on Wednesdays.
 */
class ClosedDaysTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    @Test
    @DisplayName("No fixed site has any slot on a Sunday")
    void noSlotsOnSundays() {
        LocalDate sunday = firstSundayInHorizon();
        for (SiteRecord site : h.data().allSites()) {
            if (site.isMobile()) {
                continue;
            }
            assertFalse(site.isOpenOn(sunday),
                    site.siteId() + " should be closed on Sunday " + sunday);
            for (String type : site.phlebotomyTypesOffered()) {
                assertTrue(h.data().slots(site.siteId(), type, sunday, sunday, false).isEmpty(),
                        site.siteId() + " should have no " + type + " slots on Sunday " + sunday);
            }
        }
    }

    @Test
    @DisplayName("FS-MESA has no slots on a Wednesday, and other sites do")
    void mesaIsClosedOnWednesdays() {
        LocalDate wednesday = firstInHorizon(DayOfWeek.WEDNESDAY);

        List<SlotSnapshot> mesa = h.data().slots("FS-MESA", PhlebotomyType.WB.code(),
                wednesday, wednesday, false);
        assertTrue(mesa.isEmpty(), "FS-MESA should have no slots on Wednesday " + wednesday);

        List<SlotSnapshot> tempe = h.data().slots("FS-TEMPE", PhlebotomyType.WB.code(),
                wednesday, wednesday, false);
        assertFalse(tempe.isEmpty(), "FS-TEMPE should still be open on Wednesday " + wednesday);
    }

    @Test
    @DisplayName("FS-MESA's Operating Days exclude every Sunday and Wednesday")
    void mesaOperatingDaysExcludeSundaysAndWednesdays() {
        SiteRecord mesa = h.data().site("FS-MESA");
        List<LocalDate> operating = mesa.operatingDaysBetween(h.today(), h.data().horizonEnd());

        assertFalse(operating.isEmpty(), "FS-MESA should be open on some days in the horizon");
        for (LocalDate day : operating) {
            assertTrue(day.getDayOfWeek() != DayOfWeek.SUNDAY && day.getDayOfWeek() != DayOfWeek.WEDNESDAY,
                    "FS-MESA Operating Days should not contain " + day.getDayOfWeek() + " " + day);
        }
        // 21 days from a Monday contains 3 Sundays and 3 Wednesdays.
        assertEquals(SchedulingClock.HORIZON_DAYS - 6, operating.size(),
                "FS-MESA should be open on every horizon day except Sundays and Wednesdays");
    }

    @Test
    @DisplayName("Get Time Slots returns nothing for FS-MESA on a Wednesday")
    void getTimeSlotsIsEmptyForMesaOnWednesday() {
        LocalDate wednesday = firstInHorizon(DayOfWeek.WEDNESDAY);
        Outcome<List<SlotSnapshot>> outcome =
                h.service().getTimeSlots("FS-MESA", wednesday, wednesday, PhlebotomyType.WB.code());

        assertTrue(outcome.isOk(), "a closed day is a normal, successful answer - not an error");
        assertTrue(outcome.value().isEmpty());
    }

    @Test
    @DisplayName("Other fixed sites are open Monday to Saturday, 07:00 to 19:00")
    void fixedSitesOpenMondayToSaturday() {
        SiteRecord scottsdale = h.data().site("FS-SCOTTSDALE");
        assertEquals("07:00", scottsdale.openTime().toString());
        assertEquals("19:00", scottsdale.closeTime().toString());
        for (DayOfWeek day : DayOfWeek.values()) {
            LocalDate date = firstInHorizon(day);
            assertEquals(day != DayOfWeek.SUNDAY, scottsdale.isOpenOn(date),
                    "FS-SCOTTSDALE open on " + day + "?");
        }
    }

    private LocalDate firstSundayInHorizon() {
        return firstInHorizon(DayOfWeek.SUNDAY);
    }

    private LocalDate firstInHorizon(DayOfWeek day) {
        for (LocalDate d = h.today(); !d.isAfter(h.data().horizonEnd()); d = d.plusDays(1)) {
            if (d.getDayOfWeek() == day) {
                return d;
            }
        }
        throw new IllegalStateException("No " + day + " within the horizon");
    }
}
