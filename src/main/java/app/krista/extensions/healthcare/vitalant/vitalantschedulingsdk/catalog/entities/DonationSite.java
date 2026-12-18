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
 * A place a donor can give blood — either a permanent Vitalant donation centre ({@code Fixed}) or a
 * mobile blood drive ({@code Mobile}) that runs on one day at a school, campus or workplace.
 *
 * <p>{@code Drive Code} and {@code Sponsor} are populated for mobile drives only; {@code Distance
 * Miles} is populated only by {@code Get Donation Sites} when the caller supplied a location to
 * measure from.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
@Entity(name = "Donation Site", id = "localDomainEntity_3f1b7c42-9a06-4f58-8c21-5d0e7a1b4c93",
        primaryKey = "Site ID", supportStore = false,
        description = "A Vitalant donation centre or mobile blood drive where a donor can give.")
public class DonationSite {

    @Field.Text(name = "Site ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String siteId;

    @ToString
    @Field.Text(name = "Name", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public String name;

    @Field.Text(name = "Site Type", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String siteType;

    @Field.Text(name = "Address", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public String address;

    @Field.Text(name = "City", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String city;

    @Field.Text(name = "State", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String state;

    @Field.Text(name = "ZIP", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String zip;

    @Field(name = "Latitude", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double latitude;

    @Field(name = "Longitude", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double longitude;

    @Field.Boolean(name = "Open To Public", required = false, attributes = {}, options = {})
    public Boolean openToPublic;

    @Field.Desc(name = "Phlebotomy Types Offered", type = "[ Text ]", required = false,
            description = "Donation type codes this site offers, e.g. WB, PLT, PLS, PR.")
    public List<String> phlebotomyTypesOffered;

    @Field.Text(name = "Drive Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String driveCode;

    @Field.Text(name = "Sponsor", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String sponsor;

    @Field.Desc(name = "Operating Days", type = "[ Date ]", required = false,
            description = "Days within the next 21 on which this site is open.")
    public List<Long> operatingDays;

    @Field.Text(name = "Open Time", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String openTime;

    @Field.Text(name = "Close Time", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String closeTime;

    @Field(name = "Distance Miles", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public Double distanceMiles;

    /** Insertion-ordered field map keyed by the @Field display names. */
    public Map<String, Object> toFields() {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Site ID", siteId);
        f.put("Name", name);
        f.put("Site Type", siteType);
        f.put("Address", address);
        f.put("City", city);
        f.put("State", state);
        f.put("ZIP", zip);
        f.put("Latitude", latitude);
        f.put("Longitude", longitude);
        f.put("Open To Public", openToPublic);
        f.put("Phlebotomy Types Offered", phlebotomyTypesOffered);
        f.put("Drive Code", driveCode);
        f.put("Sponsor", sponsor);
        f.put("Operating Days", operatingDays);
        f.put("Open Time", openTime);
        f.put("Close Time", closeTime);
        f.put("Distance Miles", distanceMiles);
        return f;
    }
}
