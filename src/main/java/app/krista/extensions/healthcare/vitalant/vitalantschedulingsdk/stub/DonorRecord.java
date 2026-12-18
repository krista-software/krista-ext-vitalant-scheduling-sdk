package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDate;
import java.util.List;

/** A canned donor or prospect. Immutable — bookings are held separately on {@link SchedulingData}. */
public final class DonorRecord {

    private final String donorId;
    private final String firstName;
    private final String lastName;
    private final String zip;
    private final String preferredLanguage;
    private final LocalDate lastDonationDate;
    private final String lastDonationSiteId;
    private final String lastDonationTypeCode;
    private final boolean clinicalDeferral;
    private final List<String> recentSiteIds;

    public DonorRecord(String donorId, String firstName, String lastName, String zip, String preferredLanguage,
                       LocalDate lastDonationDate, String lastDonationSiteId, String lastDonationTypeCode,
                       boolean clinicalDeferral, List<String> recentSiteIds) {
        this.donorId = donorId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.zip = zip;
        this.preferredLanguage = preferredLanguage;
        this.lastDonationDate = lastDonationDate;
        this.lastDonationSiteId = lastDonationSiteId;
        this.lastDonationTypeCode = lastDonationTypeCode;
        this.clinicalDeferral = clinicalDeferral;
        this.recentSiteIds = List.copyOf(recentSiteIds);
    }

    public String donorId() { return donorId; }
    public String firstName() { return firstName; }
    public String lastName() { return lastName; }
    public String zip() { return zip; }
    public String preferredLanguage() { return preferredLanguage; }
    public LocalDate lastDonationDate() { return lastDonationDate; }
    public String lastDonationSiteId() { return lastDonationSiteId; }
    public String lastDonationTypeCode() { return lastDonationTypeCode; }
    public boolean clinicalDeferral() { return clinicalDeferral; }

    /** Sites this donor last gave at, most recent first, already capped at 3 by the data factory. */
    public List<String> recentSiteIds() { return recentSiteIds; }
}
