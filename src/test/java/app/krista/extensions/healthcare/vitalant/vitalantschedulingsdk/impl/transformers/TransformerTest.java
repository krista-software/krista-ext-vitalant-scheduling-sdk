package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.DonationSite;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.DonorContext;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.Eligibility;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.TimeSlot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.DonorContextResult;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Stub records to Krista entities: field names, date conversion, and the null-in to null-out rule. */
class TransformerTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    @Test
    @DisplayName("Every transformer returns null for null input")
    void nullInNullOut() {
        assertNull(DonationSiteTransformer.transform(null, h.today()));
        assertNull(TimeSlotTransformer.transform(null));
        assertNull(AppointmentTransformer.transform(null));
        assertNull(EligibilityTransformer.transform(null));
        assertNull(DonorContextTransformer.transform(null));
        assertTrue(TimeSlotTransformer.transformList(null).isEmpty());
        assertTrue(AppointmentTransformer.transformList(null).isEmpty());
    }

    @Test
    @DisplayName("A fixed site maps with HH:MM times, its operating days, and no drive code")
    void fixedSiteMapping() {
        SiteRecord mesa = h.data().site("FS-MESA");
        DonationSite entity = DonationSiteTransformer.transform(mesa, 7.5d, h.today());

        assertEquals("FS-MESA", entity.siteId);
        assertEquals("Fixed", entity.siteType);
        assertEquals("Mesa", entity.city);
        assertEquals("AZ", entity.state);
        assertEquals("85201", entity.zip);
        assertEquals("07:00", entity.openTime);
        assertEquals("19:00", entity.closeTime);
        assertEquals(Boolean.TRUE, entity.openToPublic);
        assertEquals(7.5d, entity.distanceMiles);
        assertNull(entity.driveCode, "a fixed centre has no drive code");
        assertNull(entity.sponsor);
        assertEquals(PhlebotomyType.allCodes(), entity.phlebotomyTypesOffered);
        assertEquals(SchedulingClock.HORIZON_DAYS - 6, entity.operatingDays.size(),
                "21 days less three Sundays and three Wednesdays");
    }

    @Test
    @DisplayName("A mobile drive maps with its code, sponsor and single operating day")
    void mobileSiteMapping() {
        DonationSite entity = DonationSiteTransformer.transform(
                h.data().siteByCode("GLENHS"), h.today());

        assertEquals("MD-GLENDALE-HS", entity.siteId);
        assertEquals("Mobile", entity.siteType);
        assertEquals("GLENHS", entity.driveCode);
        assertEquals("Glendale High School", entity.sponsor);
        assertEquals("09:00", entity.openTime);
        assertEquals("14:00", entity.closeTime);
        assertEquals(1, entity.operatingDays.size(), "a drive runs on exactly one day");
        assertEquals(SchedulingClock.toEpochMillis(h.today().plusDays(8)), entity.operatingDays.get(0));
        assertNull(entity.distanceMiles, "no distance unless the search supplied a location");
    }

    @Test
    @DisplayName("A slot maps to epoch millis in the Arizona zone")
    void slotMapping() {
        SlotSnapshot slot = h.data().slots("FS-TEMPE", PhlebotomyType.WB.code(),
                h.today(), h.today(), true).get(0);
        TimeSlot entity = TimeSlotTransformer.transform(slot);

        assertEquals(slot.slotId(), entity.slotId);
        assertEquals("FS-TEMPE", entity.siteId);
        assertEquals(SchedulingClock.toEpochMillis(slot.slotStart()), entity.slotStart);
        assertEquals(SchedulingClock.toEpochMillis(slot.slotEnd()), entity.slotEnd);
        assertEquals(2d, entity.capacity);
        assertEquals(0d, entity.booked);
        assertEquals(Boolean.TRUE, entity.available);
        assertEquals("Low", entity.utilisationFlag);
    }

    @Test
    @DisplayName("Eligibility maps every field, with dates as epoch millis")
    void eligibilityMapping() {
        Eligibility entity = EligibilityTransformer.transform(
                h.data().eligibility("D-1001", PhlebotomyType.WB.code()));

        assertEquals("D-1001", entity.donorId);
        assertEquals("WB", entity.phlebotomyTypeCode);
        assertEquals("None", entity.deferralFlag);
        assertEquals(SchedulingClock.toEpochMillis(h.today().minusDays(70)), entity.lastDonationDate);
        assertEquals(SchedulingClock.toEpochMillis(h.today().minusDays(14)), entity.eligibilityDate);
        assertEquals("FS-SCOTTSDALE", entity.lastDonationSiteId);
    }

    @Test
    @DisplayName("Donor Context carries its three composite fields as inline objects, not entities")
    void donorContextMapping() {
        DonorContextResult result = h.service().getSchedulingContext("D-1002").value();
        DonorContext entity = DonorContextTransformer.transform(result);

        assertEquals("D-1002", entity.donorId);
        assertEquals("James", entity.firstName);
        assertEquals("Carter", entity.lastName);
        assertEquals("85004", entity.zip);
        assertEquals("en", entity.preferredLanguage);

        Map<String, Object> lastDonation = entity.lastDonation;
        assertNotNull(lastDonation);
        assertEquals("PLT", lastDonation.get("Phlebotomy Type Code"));
        assertEquals("DateBased", lastDonation.get("Deferral Flag"));

        List<Map<String, Object>> upcoming = entity.upcomingAppointments;
        assertEquals(1, upcoming.size());
        assertEquals("FS-PHOENIX-CENTRAL", upcoming.get(0).get("Site ID"));
        assertEquals("Booked", upcoming.get(0).get("Status"));

        List<Map<String, Object>> recent = entity.recentSites;
        assertEquals(1, recent.size());
        assertEquals("FS-PHOENIX-CENTRAL", recent.get(0).get("Site ID"));
        assertFalse(recent.get(0).containsKey("Operating Days"),
                "the inline Recent Sites shape deliberately omits Operating Days");
    }

    @Test
    @DisplayName("toFields() keys match the @Field display names the conversations bind to")
    void toFieldsKeys() {
        DonationSite site = DonationSiteTransformer.transform(h.data().site("FS-TEMPE"), h.today());
        assertTrue(site.toFields().keySet().containsAll(List.of(
                "Site ID", "Name", "Site Type", "Address", "City", "State", "ZIP", "Latitude",
                "Longitude", "Open To Public", "Phlebotomy Types Offered", "Drive Code", "Sponsor",
                "Operating Days", "Open Time", "Close Time", "Distance Miles")));

        Eligibility eligibility = EligibilityTransformer.transform(
                h.data().eligibility("D-1001", "WB"));
        assertTrue(eligibility.toFields().keySet().containsAll(List.of(
                "Donor ID", "Phlebotomy Type Code", "Eligibility Date", "Deferral Flag",
                "Last Donation Date", "Last Donation Site ID", "Last Donation Type Code")));
    }
}
