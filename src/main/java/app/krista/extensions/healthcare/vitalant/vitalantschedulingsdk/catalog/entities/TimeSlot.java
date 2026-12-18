package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities;

import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Entity;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.ToString;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * One bookable 15-minute appointment slot at a donation site, for one phlebotomy type.
 *
 * <p>{@code Get Time Slots} returns only slots with {@code Available = true}. {@code Utilisation
 * Flag} is a hint for the conversation — {@code High} means the site is busy around that time, so
 * it is worth offering an alternative.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
@Entity(name = "Time Slot", id = "localDomainEntity_6c8d1e05-24b7-4a93-9f10-7b2c6e9d8a41",
        primaryKey = "Slot ID", supportStore = false,
        description = "A bookable 15-minute appointment slot at a donation site for one phlebotomy type.")
public class TimeSlot {

    @ToString
    @Field.Text(name = "Slot ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public String slotId;

    @Field.Text(name = "Site ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String siteId;

    @Field.Date(name = "Slot Start", required = false, includeTimeOfDay = true,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy h:mm a'")}, options = {})
    public Long slotStart;

    @Field.Date(name = "Slot End", required = false, includeTimeOfDay = true,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy h:mm a'")}, options = {})
    public Long slotEnd;

    @Field.Text(name = "Phlebotomy Type Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String phlebotomyTypeCode;

    @Field(name = "Capacity", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double capacity;

    @Field(name = "Booked", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double booked;

    @Field.Boolean(name = "Available", required = false, attributes = {}, options = {})
    public Boolean available;

    @Field.Text(name = "Utilisation Flag", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String utilisationFlag;

    /** Insertion-ordered field map keyed by the @Field display names. */
    public Map<String, Object> toFields() {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Slot ID", slotId);
        f.put("Site ID", siteId);
        f.put("Slot Start", slotStart);
        f.put("Slot End", slotEnd);
        f.put("Phlebotomy Type Code", phlebotomyTypeCode);
        f.put("Capacity", capacity);
        f.put("Booked", booked);
        f.put("Available", available);
        f.put("Utilisation Flag", utilisationFlag);
        return f;
    }
}
