package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities;

import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Entity;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.ToString;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Whether, and from when, a donor may give a particular phlebotomy type.
 *
 * <p>{@code Eligibility Date} is the donor's last donation of that type plus its interval — whole
 * blood 56 days, platelets 7, plasma 28, Power Red 112. {@code Deferral Flag} is {@code Clinical}
 * for a donor deferred on medical grounds (hand to an agent), {@code DateBased} while the
 * eligibility date is still in the future, and {@code None} once it has passed.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
@Entity(name = "Eligibility", id = "localDomainEntity_d47e0a19-6b32-4c75-8e94-2f1a9c3b5d78",
        primaryKey = "Donor ID", supportStore = false,
        description = "When a donor becomes eligible to give a given phlebotomy type, and why not yet.")
public class Eligibility {

    @ToString
    @Field.Text(name = "Donor ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String donorId;

    @Field.Text(name = "Phlebotomy Type Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String phlebotomyTypeCode;

    @Field.Date(name = "Eligibility Date", required = false, includeTimeOfDay = false,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy'")}, options = {})
    public Long eligibilityDate;

    @Field.Text(name = "Deferral Flag", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String deferralFlag;

    @Field.Date(name = "Last Donation Date", required = false, includeTimeOfDay = false,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M"),
                          @Attribute(name = "dateFormat", value = "'MMM DD, yyyy'")}, options = {})
    public Long lastDonationDate;

    @Field.Text(name = "Last Donation Site ID", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    public String lastDonationSiteId;

    @Field.Text(name = "Last Donation Type Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    public String lastDonationTypeCode;

    /** Insertion-ordered field map keyed by the @Field display names. */
    public Map<String, Object> toFields() {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Donor ID", donorId);
        f.put("Phlebotomy Type Code", phlebotomyTypeCode);
        f.put("Eligibility Date", eligibilityDate);
        f.put("Deferral Flag", deferralFlag);
        f.put("Last Donation Date", lastDonationDate);
        f.put("Last Donation Site ID", lastDonationSiteId);
        f.put("Last Donation Type Code", lastDonationTypeCode);
        return f;
    }
}
