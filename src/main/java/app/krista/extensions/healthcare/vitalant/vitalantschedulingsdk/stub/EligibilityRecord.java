package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDate;

/**
 * The computed eligibility answer for one donor and one phlebotomy type.
 *
 * <p>Eligibility date = last donation date + the type's interval (WB +56, PLT +7, PLS +28, PR +112).
 * The deferral flag is {@code Clinical} for a clinically deferred donor regardless of type,
 * {@code DateBased} while the eligibility date is still in the future, and {@code None} once it has
 * passed.
 */
public final class EligibilityRecord {

    public static final String DEFERRAL_NONE = "None";
    public static final String DEFERRAL_DATE_BASED = "DateBased";
    public static final String DEFERRAL_CLINICAL = "Clinical";

    private final String donorId;
    private final String phlebotomyTypeCode;
    private final LocalDate eligibilityDate;
    private final String deferralFlag;
    private final LocalDate lastDonationDate;
    private final String lastDonationSiteId;
    private final String lastDonationTypeCode;

    public EligibilityRecord(String donorId, String phlebotomyTypeCode, LocalDate eligibilityDate,
                             String deferralFlag, LocalDate lastDonationDate, String lastDonationSiteId,
                             String lastDonationTypeCode) {
        this.donorId = donorId;
        this.phlebotomyTypeCode = phlebotomyTypeCode;
        this.eligibilityDate = eligibilityDate;
        this.deferralFlag = deferralFlag;
        this.lastDonationDate = lastDonationDate;
        this.lastDonationSiteId = lastDonationSiteId;
        this.lastDonationTypeCode = lastDonationTypeCode;
    }

    public String donorId() { return donorId; }
    public String phlebotomyTypeCode() { return phlebotomyTypeCode; }
    public LocalDate eligibilityDate() { return eligibilityDate; }
    public String deferralFlag() { return deferralFlag; }
    public LocalDate lastDonationDate() { return lastDonationDate; }
    public String lastDonationSiteId() { return lastDonationSiteId; }
    public String lastDonationTypeCode() { return lastDonationTypeCode; }

    /** True when the donor may give this type on {@code date}. */
    public boolean eligibleOn(LocalDate date) {
        if (DEFERRAL_CLINICAL.equals(deferralFlag)) {
            return false;
        }
        return eligibilityDate == null || !eligibilityDate.isAfter(date);
    }
}
