package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ZipCentroids;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** R2 and R3 and R8 — finding a site by location, by history, and by spoken code. */
class GetDonationSitesTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    private Outcome<List<SiteResult>> search(String zip, Double radius) {
        return h.service().getDonationSites(h.today(), h.today().plusDays(20), null, zip, null, null,
                null, null, radius, null, null);
    }

    @Test
    @DisplayName("A search from ZIP 85251 puts FS-SCOTTSDALE first, nearest first")
    void nearestFirstFromScottsdale() {
        Outcome<List<SiteResult>> outcome = search("85251", 50d);

        assertEquals(ResultCode.OK, outcome.code());
        List<SiteResult> results = outcome.value();
        assertFalse(results.isEmpty());
        assertEquals("FS-SCOTTSDALE", results.get(0).site().siteId());
        assertEquals(0d, results.get(0).distanceMiles(), 0.01d);

        List<Double> distances = results.stream().map(SiteResult::distanceMiles).toList();
        assertEquals(distances.stream().sorted(Comparator.naturalOrder()).toList(), distances,
                "results must be ordered by Distance Miles ascending");
    }

    @Test
    @DisplayName("With no location at all, sites come back without a distance, ordered by Site ID")
    void noLocationSortsBySiteId() {
        Outcome<List<SiteResult>> outcome = h.service().getDonationSites(
                h.today(), h.today().plusDays(20), null, null, null, null, null, null, null, null, null);

        assertEquals(ResultCode.OK, outcome.code());
        List<SiteResult> results = outcome.value();
        assertFalse(results.isEmpty());
        results.forEach(r -> assertNull(r.distanceMiles(),
                "Distance Miles must be empty when there is nothing to measure from"));

        List<String> ids = results.stream().map(r -> r.site().siteId()).toList();
        assertEquals(ids.stream().sorted().toList(), ids, "results must be ordered by Site ID");
        assertTrue(outcome.message().contains("No location"), outcome.message());
    }

    @Test
    @DisplayName("Radius Miles defaults to 10 and excludes anything further away")
    void radiusDefaultsToTen() {
        Outcome<List<SiteResult>> outcome = search("85251", null);

        assertTrue(outcome.message().contains("10 miles"), outcome.message());
        outcome.value().forEach(r -> assertTrue(r.distanceMiles() <= SchedulingService.DEFAULT_RADIUS_MILES,
                r.site().siteId() + " at " + r.distanceMiles() + " miles should be outside a 10-mile radius"));
        assertTrue(outcome.value().stream().noneMatch(r -> r.site().siteId().equals("FS-TUCSON")),
                "Tucson is well over 10 miles from Scottsdale");
    }

    @Test
    @DisplayName("An unknown ZIP falls back to a flat 25 miles and is NOT filtered out by the radius")
    void unknownZipFallsBackByState() {
        Outcome<List<SiteResult>> outcome = h.service().getDonationSites(h.today(),
                h.today().plusDays(20), null, "99999", null, "AZ", null, null, 10d, null, null);

        assertEquals(ResultCode.OK, outcome.code());
        assertFalse(outcome.value().isEmpty(),
                "the fallback would be useless if a 10-mile radius then excluded every site");
        outcome.value().forEach(r -> assertEquals(ZipCentroids.FALLBACK_DISTANCE_MILES,
                r.distanceMiles(), 0.001d));
        assertTrue(outcome.message().contains("not in the stub's centroid table"), outcome.message());
    }

    @Test
    @DisplayName("Open To Public Only defaults to true and hides the private Acme drive")
    void privateDriveIsHiddenByDefault() {
        Outcome<List<SiteResult>> shown = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                null, null, null, null, null, null, null, "Mobile", null);
        assertTrue(shown.value().stream().noneMatch(r -> r.site().siteId().equals("MD-ACME-PRIVATE")));

        Outcome<List<SiteResult>> all = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                null, null, null, null, null, null, null, "Mobile", false);
        assertTrue(all.value().stream().anyMatch(r -> r.site().siteId().equals("MD-ACME-PRIVATE")));
    }

    @Test
    @DisplayName("Site Type filters to fixed centres, mobile drives, or both")
    void siteTypeFilter() {
        List<SiteResult> fixed = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                null, null, null, null, null, null, null, "Fixed", null).value();
        assertEquals(6, fixed.size());
        fixed.forEach(r -> assertEquals(SiteRecord.TYPE_FIXED, r.site().siteType()));

        List<SiteResult> mobile = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                null, null, null, null, null, null, null, "Mobile", null).value();
        assertEquals(3, mobile.size(), "three of the four drives are open to the public");
        mobile.forEach(r -> assertEquals(SiteRecord.TYPE_MOBILE, r.site().siteType()));

        List<SiteResult> any = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                null, null, null, null, null, null, null, "Any", null).value();
        assertEquals(fixed.size() + mobile.size(), any.size());
    }

    @Test
    @DisplayName("A phlebotomy type filter excludes FS-GLENDALE, which offers WB and PR only")
    void phlebotomyTypeFilter() {
        List<SiteResult> platelets = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                PhlebotomyType.PLT.code(), null, null, null, null, null, null, "Fixed", null).value();
        assertTrue(platelets.stream().noneMatch(r -> r.site().siteId().equals("FS-GLENDALE")));

        List<SiteResult> wholeBlood = h.service().getDonationSites(h.today(), h.today().plusDays(20),
                PhlebotomyType.WB.code(), null, null, null, null, null, null, "Fixed", null).value();
        assertTrue(wholeBlood.stream().anyMatch(r -> r.site().siteId().equals("FS-GLENDALE")));
    }

    @Test
    @DisplayName("A date range with no open day excludes the site")
    void dateRangeFilter() {
        // MD-TUCSON-MALL runs on exactly one day, 12 days out.
        List<SiteResult> early = h.service().getDonationSites(h.today(), h.today().plusDays(5),
                null, null, null, null, null, null, null, "Mobile", null).value();
        assertTrue(early.stream().noneMatch(r -> r.site().siteId().equals("MD-TUCSON-MALL")));

        List<SiteResult> later = h.service().getDonationSites(h.today().plusDays(12),
                h.today().plusDays(12), null, null, null, null, null, null, null, "Mobile", null).value();
        assertTrue(later.stream().anyMatch(r -> r.site().siteId().equals("MD-TUCSON-MALL")));
    }

    @Test
    @DisplayName("A reversed date range and an unknown type are INVALID_INPUT")
    void invalidInputs() {
        assertEquals(ResultCode.INVALID_INPUT, h.service().getDonationSites(h.today().plusDays(3),
                h.today(), null, null, null, null, null, null, null, null, null).code());

        assertEquals(ResultCode.INVALID_INPUT, h.service().getDonationSites(h.today(),
                h.today().plusDays(3), "XYZ", null, null, null, null, null, null, null, null).code());
    }

    @Test
    @DisplayName("Scenario Seed 'no-sites' returns an empty list, still OK")
    void noSitesSeed() {
        TestHarness.Harness empty = TestHarness.harness(ScenarioSeed.NO_SITES, h.today());

        Outcome<List<SiteResult>> outcome = empty.service().getDonationSites(empty.today(),
                empty.today().plusDays(20), null, "85251", null, null, null, null, 50d, null, null);

        assertEquals(ResultCode.OK, outcome.code());
        assertTrue(outcome.value().isEmpty());
        assertTrue(outcome.message().contains("no-sites"));
    }

    @Test
    @DisplayName("R3 returns a donor's recent sites, most recent first, at most three")
    void recentSites() {
        Outcome<List<SiteRecord>> maria = h.service().getRecentDonationSites("D-1001");
        assertEquals(ResultCode.OK, maria.code());
        assertEquals(1, maria.value().size());
        assertEquals("FS-SCOTTSDALE", maria.value().get(0).siteId());

        Outcome<List<SiteRecord>> ana = h.service().getRecentDonationSites("D-1003");
        assertEquals("MD-GLENDALE-HS", ana.value().get(0).siteId());

        for (String donorId : List.of("D-1001", "D-1002", "D-1003", "D-1004", "D-1005")) {
            assertTrue(h.service().getRecentDonationSites(donorId).value().size() <= 3,
                    donorId + " should have at most three recent sites");
        }

        assertEquals(ResultCode.NOT_FOUND, h.service().getRecentDonationSites("D-9999").code());
    }

    @Test
    @DisplayName("R8 finds a drive by its spoken code, case-insensitively")
    void siteByCode() {
        Outcome<SiteRecord> acme = h.service().getDonationSiteByCode("ACME", null);
        assertEquals(ResultCode.OK, acme.code());
        assertFalse(acme.value().openToPublic(), "ACME is a private workplace drive");
        assertTrue(acme.message().contains("not open to the public"));

        Outcome<SiteRecord> glenhs = h.service().getDonationSiteByCode("glenhs", null);
        assertEquals(ResultCode.OK, glenhs.code());
        assertTrue(glenhs.value().openToPublic());
        assertEquals(List.of("WB", "PR"), glenhs.value().phlebotomyTypesOffered());

        assertEquals(ResultCode.NOT_FOUND, h.service().getDonationSiteByCode("NOPE", null).code());
    }

    @Test
    @DisplayName("R8 with a Date the drive is not running on is NOT_FOUND")
    void siteByCodeOnTheWrongDate() {
        Outcome<SiteRecord> onTheDay =
                h.service().getDonationSiteByCode("GLENHS", h.today().plusDays(8));
        assertEquals(ResultCode.OK, onTheDay.code());
        assertNotNull(onTheDay.value());

        Outcome<SiteRecord> otherDay =
                h.service().getDonationSiteByCode("GLENHS", h.today().plusDays(9));
        assertEquals(ResultCode.NOT_FOUND, otherDay.code());
    }
}
