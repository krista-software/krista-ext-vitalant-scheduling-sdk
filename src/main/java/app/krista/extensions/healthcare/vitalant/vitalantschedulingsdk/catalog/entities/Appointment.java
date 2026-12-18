package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities;

import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Entity;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.ToString;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A donation appointment held by a donor.
 *
 * <p>{@code Confirmation ID} is the short reference a donor is read back over the phone.
 * {@code Request Key} is the idempotency key the booking was made with — replaying it returns this
 * same appointment rather than creating a second one.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
@Entity(name = "Appointment", id = "localDomainEntity_b2a94f37-0c5e-4d81-96a3-1e8f5c7d2b60",
        primaryKey = "Appointment ID", supportStore = false,
        description = "A donation appointment: who, where, when, which phlebotomy type, and its status.")
public class Appointment {

    @Field.Text(name = "Appointment ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String appointmentId;

    @ToString
    @Field.Text(name = "Confirmation ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String confirmationId;

    @Field.Text(name = "Donor ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String donorId;

    @Field.Text(name = "Site ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String siteId;

    @Field.Text(name = "Site Name", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public String siteName;

    @Field.Date(name = "Slot Start", required = false, includeTimeOfDay = true,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy h:mm a'")}, options = {})
    public Long slotStart;

    @Field.Text(name = "Phlebotomy Type Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String phlebotomyTypeCode;

    @Field.Text(name = "Status", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String status;

    @Field.Text(name = "Booking Source", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String bookingSource;

    @Field.Text(name = "Request Key", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String requestKey;

    @Field.Date(name = "Created At", required = false, includeTimeOfDay = true,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy h:mm:ss a'")}, options = {})
    public Long createdAt;

    /** Insertion-ordered field map keyed by the @Field display names. */
    public Map<String, Object> toFields() {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Appointment ID", appointmentId);
        f.put("Confirmation ID", confirmationId);
        f.put("Donor ID", donorId);
        f.put("Site ID", siteId);
        f.put("Site Name", siteName);
        f.put("Slot Start", slotStart);
        f.put("Phlebotomy Type Code", phlebotomyTypeCode);
        f.put("Status", status);
        f.put("Booking Source", bookingSource);
        f.put("Request Key", requestKey);
        f.put("Created At", createdAt);
        return f;
    }
}
