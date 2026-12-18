package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.TestHarness;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.EligibilityRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** R1 — the five canned donors and the +56 / +7 / +28 / +112 interval table. */
class GetEligibilityTest {

    private final TestHarness.Harness h = TestHarness.defaultHarness();

    @Test
    @DisplayName("D-1001 gave whole blood 70 days ago and is eligible now")
    void mariaLopezIsEligible() {
        Outcome<EligibilityRecord> outcome = h.service().getEligibility("D-1001", "WB");

        assertEquals(ResultCode.OK, outcome.code());
        EligibilityRecord e = outcome.value();
        assertEquals(h.today().minusDays(70), e.lastDonationDate());
        assertEquals(h.today().minusDays(70).plusDays(56), e.eligibilityDate());
        assertEquals(EligibilityRecord.DEFERRAL_NONE, e.deferralFlag());
        assertEquals("FS-SCOTTSDALE", e.lastDonationSiteId());
        assertTrue(e.eligibleOn(h.today()));
    }

    @Test
    @DisplayName("D-1002 gave platelets 5 days ago and is eligible in 2 days")
    void jamesCarterIsEligibleInTwoDays() {
        EligibilityRecord e = h.service().getEligibility("D-1002", "PLT").value();

        assertEquals(h.today().plusDays(2), e.eligibilityDate(), "5 days ago + 7 days");
        assertEquals(EligibilityRecord.DEFERRAL_DATE_BASED, e.deferralFlag());
        assertTrue(e.eligibleOn(h.today().plusDays(2)));
    }

    @Test
    @DisplayName("D-1003's eligibility date is 36 days out, past the 21-day horizon")
    void anaRuizIsNotYetEligible() {
        EligibilityRecord e = h.service().getEligibility("D-1003", "WB").value();

        assertEquals(h.today().plusDays(36), e.eligibilityDate(), "20 days ago + 56 days");
        assertEquals(EligibilityRecord.DEFERRAL_DATE_BASED, e.deferralFlag());
        assertTrue(e.eligibilityDate().isAfter(h.data().horizonEnd()),
                "this is the 'not yet eligible' conversation path, so it must fall outside the horizon");
        assertEquals("MD-GLENDALE-HS", e.lastDonationSiteId(), "her last donation was at a mobile drive");
    }

    @Test
    @DisplayName("D-1004 is clinically deferred for every phlebotomy type")
    void robertKingIsClinicallyDeferred() {
        for (String code : PhlebotomyType.allCodes()) {
            EligibilityRecord e = h.service().getEligibility("D-1004", code).value();
            assertEquals(EligibilityRecord.DEFERRAL_CLINICAL, e.deferralFlag(), "for type " + code);
            assertTrue(!e.eligibleOn(h.today().plusYears(5)),
                    "a clinical deferral is never cleared by time passing");
        }
    }

    @Test
    @DisplayName("D-1005 gave plasma 40 days ago and is eligible now")
    void linChenIsEligible() {
        EligibilityRecord e = h.service().getEligibility("D-1005", "PLS").value();

        assertEquals(h.today().minusDays(40).plusDays(28), e.eligibilityDate());
        assertEquals(EligibilityRecord.DEFERRAL_NONE, e.deferralFlag());
    }

    @Test
    @DisplayName("Every interval in the table is applied to the donor's last donation date")
    void intervalTable() {
        assertEquals(56, PhlebotomyType.WB.intervalDays());
        assertEquals(7, PhlebotomyType.PLT.intervalDays());
        assertEquals(28, PhlebotomyType.PLS.intervalDays());
        assertEquals(112, PhlebotomyType.PR.intervalDays());

        EligibilityRecord powerRed = h.service().getEligibility("D-1001", "PR").value();
        assertEquals(h.today().minusDays(70).plusDays(112), powerRed.eligibilityDate());
    }

    @Test
    @DisplayName("An unknown donor and an unknown type both answer NOT_FOUND")
    void unknownInputs() {
        Outcome<EligibilityRecord> unknownDonor = h.service().getEligibility("D-9999", "WB");
        assertEquals(ResultCode.NOT_FOUND, unknownDonor.code());
        assertNull(unknownDonor.value());
        assertTrue(unknownDonor.message().contains("D-9999"));

        Outcome<EligibilityRecord> unknownType = h.service().getEligibility("D-1001", "XYZ");
        assertEquals(ResultCode.NOT_FOUND, unknownType.code());
        assertTrue(unknownType.message().contains("WB"), "the message should list the known codes");
    }

    @Test
    @DisplayName("Donor IDs and type codes are matched case-insensitively")
    void lookupIsCaseInsensitive() {
        assertEquals(ResultCode.OK, h.service().getEligibility("d-1001", "wb").code());
    }
}
