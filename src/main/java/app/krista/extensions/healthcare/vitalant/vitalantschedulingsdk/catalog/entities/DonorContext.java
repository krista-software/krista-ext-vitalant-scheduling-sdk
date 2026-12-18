package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities;

import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Entity;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.ToString;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything a scheduling conversation needs about one donor, in a single object: who they are,
 * their last donation and eligibility for that same type, the appointments they already hold, and
 * the sites they have given at recently.
 *
 * <h2>Why the three composite fields are inline objects, not nested entities</h2>
 * A Krista {@code @Entity} may never declare a field typed {@code Entity(X)} or {@code [ Entity(X) ]} —
 * one entity cannot structurally nest another. {@code Last Donation}, {@code Upcoming Appointments}
 * and {@code Recent Sites} therefore use the multi-field inline-object form, which is the documented
 * alternative and preserves every field name. The data is identical to what
 * {@code Get Eligibility}, {@code Get Donor Appointments} and {@code Get Recent Donation Sites}
 * return individually.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
@Entity(name = "Donor Context", id = "localDomainEntity_90c3f6b8-5a47-4e12-b8d6-3c7e1f4a9268",
        primaryKey = "Donor ID", supportStore = false,
        description = "A donor's whole scheduling picture: identity, last donation, upcoming appointments "
                + "and recent sites, in one call.")
public class DonorContext {

    /** The inline shape of {@code Last Donation} — the Eligibility fields, flattened. */
    public static final String LAST_DONATION_TYPE =
            "{ Donor ID: Text, Phlebotomy Type Code: Text, Eligibility Date: Date, Deferral Flag: Text, "
                    + "Last Donation Date: Date, Last Donation Site ID: Text, Last Donation Type Code: Text }";

    /** The inline shape of each entry in {@code Upcoming Appointments} — the Appointment fields. */
    public static final String UPCOMING_APPOINTMENTS_TYPE =
            "[ { Appointment ID: Text, Confirmation ID: Text, Donor ID: Text, Site ID: Text, Site Name: Text, "
                    + "Slot Start: Date, Phlebotomy Type Code: Text, Status: Text, Booking Source: Text, "
                    + "Request Key: Text, Created At: Date } ]";

    /** The inline shape of each entry in {@code Recent Sites} — the Donation Site fields. */
    public static final String RECENT_SITES_TYPE =
            "[ { Site ID: Text, Name: Text, Site Type: Text, Address: Text, City: Text, State: Text, "
                    + "ZIP: Text, Latitude: Number, Longitude: Number, Open To Public: Boolean, "
                    + "Drive Code: Text, Sponsor: Text, Open Time: Text, Close Time: Text } ]";

    @ToString
    @Field.Text(name = "Donor ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String donorId;

    @Field.Text(name = "First Name", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String firstName;

    @Field.Text(name = "Last Name", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String lastName;

    @Field.Text(name = "ZIP", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String zip;

    @Field.Text(name = "Preferred Language", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String preferredLanguage;

    @Field.Desc(name = "Last Donation", type = LAST_DONATION_TYPE, required = false,
            description = "The donor's last donation and their eligibility for that same type.")
    public Map<String, Object> lastDonation;

    @Field.Desc(name = "Upcoming Appointments", type = UPCOMING_APPOINTMENTS_TYPE, required = false,
            description = "Appointments still in Booked status, earliest first.")
    public List<Map<String, Object>> upcomingAppointments;

    @Field.Desc(name = "Recent Sites", type = RECENT_SITES_TYPE, required = false,
            description = "Sites the donor has given at, most recent first, at most three.")
    public List<Map<String, Object>> recentSites;

    /** Insertion-ordered field map keyed by the @Field display names. */
    public Map<String, Object> toFields() {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Donor ID", donorId);
        f.put("First Name", firstName);
        f.put("Last Name", lastName);
        f.put("ZIP", zip);
        f.put("Preferred Language", preferredLanguage);
        f.put("Last Donation", lastDonation);
        f.put("Upcoming Appointments", upcomingAppointments);
        f.put("Recent Sites", recentSites);
        return f;
    }
}
