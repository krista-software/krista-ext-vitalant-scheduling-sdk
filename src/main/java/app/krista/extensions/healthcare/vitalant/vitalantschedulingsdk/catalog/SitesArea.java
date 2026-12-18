package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.CatalogRequest;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Field;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.DonationSite;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.TimeSlot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.AbstractArea;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.ExtensionResponses;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.TelemetryHelper;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.Validation;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers.DonationSiteTransformer;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers.TimeSlotTransformer;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.Outcome;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SiteResult;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;

import javax.inject.Inject;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Sites area — finding somewhere to give (R2, R3, R8) and what times are open there (R4).
 *
 * <p>This is also the Area the Gradle build reads the {@code @Domain} block from when it generates
 * {@code release.properties}.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
public class SitesArea extends AbstractArea {

    @Inject
    public SitesArea(SchedulingService service, TelemetryHelper telemetry, Invoker invoker) {
        super(service, telemetry, invoker);
    }

    @CatalogRequest(
            id = "localDomainRequest_2d6c8f41-9e07-4a35-b1c8-4f7a0e9d6523",
            name = "Get Donation Sites",
            description = "Finds donation centres and mobile drives open in a date range, optionally near a "
                    + "ZIP, city or coordinate pair. Results are nearest first when a location was given, "
                    + "and ordered by Site ID when none was.",
            area = "Sites",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Donation Sites", type = "[ Entity(Donation Site) ]", required = false,
            description = "Matching sites, nearest first when a location was supplied.")
    @Field(name = "Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getDonationSites(
            @Field.Date(name = "Date From", required = true, includeTimeOfDay = false,
                    allowPast = true, allowToday = true, allowFuture = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            Long dateFrom,
            @Field.Date(name = "Date To", required = true, includeTimeOfDay = false,
                    allowPast = true, allowToday = true, allowFuture = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            Long dateTo,
            @Field.Text(name = "Phlebotomy Type Code", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String phlebotomyTypeCode,
            @Field.Text(name = "ZIP", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String zip,
            @Field.Text(name = "City", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String city,
            @Field.Text(name = "State", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String state,
            @Field(name = "Latitude", type = "Number", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            Double latitude,
            @Field(name = "Longitude", type = "Number", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            Double longitude,
            @Field(name = "Radius Miles", type = "Number", required = false,
                    description = "Defaults to 10 when not supplied.",
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            Double radiusMiles,
            @Field.PickOne(name = "Site Type", values = {"Fixed", "Mobile", "Any"}, required = false,
                    description = "Defaults to Any.",
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String siteType,
            @Field.Boolean(name = "Open To Public Only", required = false,
                    description = "Defaults to true: private workplace drives are excluded.",
                    attributes = {}, options = {})
            Boolean openToPublicOnly) {
        return audited("GetDonationSites",
                inputs("Date From", dateFrom, "Date To", dateTo, "Phlebotomy Type Code", phlebotomyTypeCode,
                        "ZIP", zip, "City", city, "State", state, "Latitude", latitude,
                        "Longitude", longitude, "Radius Miles", radiusMiles, "Site Type", siteType,
                        "Open To Public Only", openToPublicOnly),
                () -> {
                    Validation.requireNonNull(dateFrom, "Date From");
                    Validation.requireNonNull(dateTo, "Date To");

                    LocalDate from = SchedulingClock.toLocalDate(dateFrom);
                    LocalDate to = SchedulingClock.toLocalDate(dateTo);
                    Outcome<List<SiteResult>> outcome = service.getDonationSites(from, to, phlebotomyTypeCode,
                            zip, city, state, latitude, longitude, radiusMiles, siteType, openToPublicOnly);

                    List<DonationSite> sites = DonationSiteTransformer.transformResults(
                            outcome.value(), SchedulingClock.today());
                    Map<String, Object> out = out();
                    out.put("Donation Sites", sites);
                    out.put("Count", count(sites));
                    result(out, "GetDonationSites", outcome);
                    return ExtensionResponses.ok(out);
                });
    }

    @CatalogRequest(
            id = "localDomainRequest_8f15b3a7-4c60-4d29-97e5-2a6b1d8c0734",
            name = "Get Recent Donation Sites",
            description = "The sites a donor has given at, most recent first, at most three. Use it to "
                    + "offer 'the same place as last time' before searching more widely.",
            area = "Sites",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Donation Sites", type = "[ Entity(Donation Site) ]", required = false,
            description = "Recent sites, most recent first, at most three.")
    @Field(name = "Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getRecentDonationSites(
            @Field.Text(name = "Donor Or Prospect ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String donorOrProspectId) {
        return audited("GetRecentDonationSites",
                inputs("Donor Or Prospect ID", donorOrProspectId),
                () -> {
                    Validation.requireNonBlank(donorOrProspectId, "Donor Or Prospect ID");

                    Outcome<List<SiteRecord>> outcome = service.getRecentDonationSites(donorOrProspectId);
                    List<DonationSite> sites = DonationSiteTransformer.transformSites(
                            outcome.value(), SchedulingClock.today());
                    Map<String, Object> out = out();
                    out.put("Donation Sites", sites);
                    out.put("Count", count(sites));
                    result(out, "GetRecentDonationSites", outcome);
                    return ExtensionResponses.ok(out);
                });
    }

    @CatalogRequest(
            id = "localDomainRequest_c70e2a94-3b18-4f56-8d02-6e9c4b7a1385",
            name = "Get Donation Site By Code",
            description = "Looks a mobile blood drive up by the short code a caller reads out, such as "
                    + "GLENHS or ACME. Matching is case-insensitive and also accepts the sponsor name.",
            area = "Sites",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Donation Site", type = "Entity(Donation Site)", required = false,
            description = "The drive the code identifies. Check Open To Public before offering it.")
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getDonationSiteByCode(
            @Field.Text(name = "Drive Or Sponsor Code", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String driveOrSponsorCode,
            @Field.Date(name = "Date", required = false, includeTimeOfDay = false,
                    allowPast = true, allowToday = true, allowFuture = true,
                    description = "Optional. When given, the drive must be running on that date.",
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            Long date) {
        return audited("GetDonationSiteByCode",
                inputs("Drive Or Sponsor Code", driveOrSponsorCode, "Date", date),
                () -> {
                    Validation.requireNonBlank(driveOrSponsorCode, "Drive Or Sponsor Code");

                    Outcome<SiteRecord> outcome = service.getDonationSiteByCode(
                            driveOrSponsorCode, SchedulingClock.toLocalDate(date));
                    Map<String, Object> out = out();
                    out.put("Donation Site",
                            DonationSiteTransformer.transform(outcome.value(), SchedulingClock.today()));
                    result(out, "GetDonationSiteByCode", outcome);
                    return ExtensionResponses.ok(out);
                });
    }

    @CatalogRequest(
            id = "localDomainRequest_4a9d6b02-7f53-4e81-9c64-3b0e8d2a5176",
            name = "Get Time Slots",
            description = "Every open 15-minute slot at a site for a phlebotomy type across a date range. "
                    + "Full slots are not returned. A range reaching past the 21-day scheduling horizon is "
                    + "clamped to it, and the Result Message says so.",
            area = "Sites",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Time Slots", type = "[ Entity(Time Slot) ]", required = false,
            description = "Open slots, earliest first. Only slots with Available = true are returned.")
    @Field(name = "Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getTimeSlots(
            @Field.Text(name = "Site ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String siteId,
            @Field.Date(name = "Date From", required = true, includeTimeOfDay = false,
                    allowPast = true, allowToday = true, allowFuture = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            Long dateFrom,
            @Field.Date(name = "Date To", required = true, includeTimeOfDay = false,
                    allowPast = true, allowToday = true, allowFuture = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            Long dateTo,
            @Field.Text(name = "Phlebotomy Type Code", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String phlebotomyTypeCode) {
        return audited("GetTimeSlots",
                inputs("Site ID", siteId, "Date From", dateFrom, "Date To", dateTo,
                        "Phlebotomy Type Code", phlebotomyTypeCode),
                () -> {
                    Validation.requireNonBlank(siteId, "Site ID");
                    Validation.requireNonNull(dateFrom, "Date From");
                    Validation.requireNonNull(dateTo, "Date To");
                    Validation.requireNonBlank(phlebotomyTypeCode, "Phlebotomy Type Code");

                    Outcome<List<SlotSnapshot>> outcome = service.getTimeSlots(siteId,
                            SchedulingClock.toLocalDate(dateFrom), SchedulingClock.toLocalDate(dateTo),
                            phlebotomyTypeCode);
                    List<TimeSlot> slots = TimeSlotTransformer.transformList(outcome.value());
                    Map<String, Object> out = out();
                    out.put("Time Slots", slots);
                    out.put("Count", count(slots));
                    result(out, "GetTimeSlots", outcome);
                    return ExtensionResponses.ok(out);
                });
    }
}
