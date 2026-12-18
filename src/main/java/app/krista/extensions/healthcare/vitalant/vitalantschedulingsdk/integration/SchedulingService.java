package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.VitalantSchedulingSdkAttributes;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.DonorRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.EligibilityRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.PhlebotomyType;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingData;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ZipCentroids;
import org.jvnet.hk2.annotations.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * The business layer behind all nine catalog requests.
 *
 * <p>Everything a request needs to decide — mode and scenario short-circuits, input validation,
 * filtering, distance, eligibility, idempotency — happens here and is returned as an
 * {@link Outcome}. The Areas above stay thin: validate, call, transform, respond.
 *
 * <p>While {@code Mode = stub} this class makes <b>no outbound network call of any kind</b>. When
 * the real Vitalant Scheduling Java SDK arrives, each method below gains an {@code sdk} branch and
 * the Areas, entities and conversations stay exactly as they are.
 */
@Service
public class SchedulingService {

    private static final Logger LOG = LoggerFactory.getLogger(SchedulingService.class);

    /** What a connection left on {@code Mode = sdk} answers, until the real SDK is wired in. */
    static final String SDK_MODE_MESSAGE =
            "The Vitalant Scheduling SDK is not yet wired up (expected end of January 2027). "
                    + "Set the connection's Mode field to 'stub' to use the canned scheduling data.";

    static final String SDK_DOWN_MESSAGE =
            "Scenario Seed 'sdk-down' is active: the scheduling back end is reporting itself unavailable.";

    /** Default radius when the caller does not give one. */
    public static final double DEFAULT_RADIUS_MILES = 10d;

    public static final String DEFAULT_BOOKING_SOURCE = "Krista Voice";

    public static final String SITE_TYPE_ANY = "Any";

    private final VitalantSchedulingSdkAttributes attributes;
    private final Supplier<SchedulingData> dataSupplier;

    @Inject
    public SchedulingService(VitalantSchedulingSdkAttributes attributes, SchedulingStore store) {
        this(attributes, store::data);
    }

    /** Test seam: drive the service from a data set built directly, with no Invoker in play. */
    public SchedulingService(VitalantSchedulingSdkAttributes attributes, Supplier<SchedulingData> dataSupplier) {
        this.attributes = attributes;
        this.dataSupplier = dataSupplier;
    }

    // =================================================================== R1 Get Eligibility

    public Outcome<EligibilityRecord> getEligibility(String donorOrProspectId, String phlebotomyTypeCode) {
        Outcome<EligibilityRecord> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();

        if (PhlebotomyType.fromCode(phlebotomyTypeCode) == null) {
            return Outcome.notFound("No eligibility is held for phlebotomy type '" + phlebotomyTypeCode
                    + "'. Known types are " + String.join(", ", PhlebotomyType.allCodes()) + ".");
        }
        EligibilityRecord eligibility = data.eligibility(donorOrProspectId, phlebotomyTypeCode);
        if (eligibility == null) {
            return Outcome.notFound(unknownDonor(donorOrProspectId));
        }
        return Outcome.ok(eligibility, describeEligibility(eligibility, data.anchorDate()));
    }

    // =================================================================== R2 Get Donation Sites

    public Outcome<List<SiteResult>> getDonationSites(LocalDate dateFrom, LocalDate dateTo,
                                                      String phlebotomyTypeCode, String zip, String city,
                                                      String state, Double latitude, Double longitude,
                                                      Double radiusMiles, String siteType,
                                                      Boolean openToPublicOnly) {
        Outcome<List<SiteResult>> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();

        if (dateFrom == null || dateTo == null) {
            return Outcome.invalidInput("Date From and Date To are both required.");
        }
        if (dateFrom.isAfter(dateTo)) {
            return Outcome.invalidInput("Date From (" + dateFrom + ") is after Date To (" + dateTo + ").");
        }
        if (phlebotomyTypeCode != null && !phlebotomyTypeCode.isBlank()
                && PhlebotomyType.fromCode(phlebotomyTypeCode) == null) {
            return Outcome.invalidInput("Phlebotomy Type Code '" + phlebotomyTypeCode + "' is not one of "
                    + String.join(", ", PhlebotomyType.allCodes()) + ".");
        }

        if (data.seed() == ScenarioSeed.NO_SITES) {
            return Outcome.ok(List.of(), "Scenario Seed 'no-sites' is active: no donation sites were returned.");
        }

        LocalDate from = max(dateFrom, data.anchorDate());
        LocalDate to = min(dateTo, data.horizonEnd());
        if (from.isAfter(to)) {
            return Outcome.ok(List.of(), "The requested dates fall entirely outside the "
                    + SchedulingClock.HORIZON_DAYS + "-day scheduling horizon; no sites to return.");
        }

        boolean publicOnly = openToPublicOnly == null || openToPublicOnly;
        String wantedType = siteType == null || siteType.isBlank() ? SITE_TYPE_ANY : siteType.trim();
        double radius = radiusMiles == null || radiusMiles <= 0 ? DEFAULT_RADIUS_MILES : radiusMiles;

        double[] reference = resolveReferencePoint(latitude, longitude, zip, city);
        boolean unknownZipFallback = reference == null && zip != null && !zip.isBlank();

        List<SiteResult> results = new ArrayList<>();
        for (SiteRecord site : data.allSites()) {
            if (publicOnly && !site.openToPublic()) {
                continue;
            }
            if (!SITE_TYPE_ANY.equalsIgnoreCase(wantedType) && !site.siteType().equalsIgnoreCase(wantedType)) {
                continue;
            }
            if (!site.offers(phlebotomyTypeCode)) {
                continue;
            }
            if (state != null && !state.isBlank() && !site.state().equalsIgnoreCase(state.trim())) {
                continue;
            }
            if (city != null && !city.isBlank() && !site.city().equalsIgnoreCase(city.trim())) {
                continue;
            }
            if (site.operatingDaysBetween(from, to).isEmpty()) {
                continue;
            }

            if (reference != null) {
                double miles = ZipCentroids.milesBetween(reference[0], reference[1],
                        site.latitude(), site.longitude());
                if (miles > radius) {
                    continue;
                }
                results.add(new SiteResult(site, miles));
            } else if (unknownZipFallback) {
                // Nearest-by-state fallback. The distance is a placeholder, not a measurement, so the
                // radius filter is deliberately NOT applied here — applying it would reject every site
                // for any radius under 25 and hand the conversation an empty list it cannot explain.
                results.add(new SiteResult(site, ZipCentroids.FALLBACK_DISTANCE_MILES));
            } else {
                results.add(SiteResult.of(site));
            }
        }

        sortSites(results);

        String message;
        if (results.isEmpty()) {
            message = "No donation sites matched.";
        } else if (reference != null) {
            message = results.size() + " site(s) within " + trimDouble(radius) + " miles, nearest first.";
        } else if (unknownZipFallback) {
            message = "ZIP '" + zip.trim() + "' is not in the stub's centroid table; returning "
                    + results.size() + " site(s) by state with an approximate distance of "
                    + trimDouble(ZipCentroids.FALLBACK_DISTANCE_MILES) + " miles.";
        } else {
            message = "No location was supplied, so " + results.size()
                    + " site(s) are returned without a distance, ordered by Site ID.";
        }
        return Outcome.ok(results, message);
    }

    // =================================================================== R3 Get Recent Donation Sites

    public Outcome<List<SiteRecord>> getRecentDonationSites(String donorOrProspectId) {
        Outcome<List<SiteRecord>> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        List<SiteRecord> recent = dataSupplier.get().recentSites(donorOrProspectId);
        if (recent == null) {
            return Outcome.notFound(unknownDonor(donorOrProspectId));
        }
        return Outcome.ok(recent, recent.isEmpty()
                ? "No previous donation sites are on file for this donor."
                : recent.size() + " recent donation site(s), most recent first.");
    }

    // =================================================================== R4 Get Time Slots

    public Outcome<List<SlotSnapshot>> getTimeSlots(String siteId, LocalDate dateFrom, LocalDate dateTo,
                                                    String phlebotomyTypeCode) {
        Outcome<List<SlotSnapshot>> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();

        SiteRecord site = data.site(siteId);
        if (site == null) {
            return Outcome.notFound("No donation site with Site ID '" + siteId + "'.");
        }
        if (dateFrom == null || dateTo == null) {
            return Outcome.invalidInput("Date From and Date To are both required.");
        }
        if (dateFrom.isAfter(dateTo)) {
            return Outcome.invalidInput("Date From (" + dateFrom + ") is after Date To (" + dateTo + ").");
        }
        PhlebotomyType type = PhlebotomyType.fromCode(phlebotomyTypeCode);
        if (type == null) {
            return Outcome.invalidInput("Phlebotomy Type Code '" + phlebotomyTypeCode + "' is not one of "
                    + String.join(", ", PhlebotomyType.allCodes()) + ".");
        }
        if (!site.offers(type.code())) {
            return Outcome.ok(List.of(), site.name() + " does not offer " + type.code()
                    + "; it offers " + String.join(", ", site.phlebotomyTypesOffered()) + ".");
        }

        LocalDate from = max(dateFrom, data.anchorDate());
        LocalDate to = min(dateTo, data.horizonEnd());
        boolean clamped = from.isAfter(dateFrom) || to.isBefore(dateTo);
        if (from.isAfter(to)) {
            return Outcome.ok(List.of(), "The requested dates fall entirely outside the "
                    + SchedulingClock.HORIZON_DAYS + "-day scheduling horizon; no slots to return.");
        }

        List<SlotSnapshot> slots = data.slots(site.siteId(), type.code(), from, to, true);
        String message = slots.size() + " open " + type.code() + " slot(s) at " + site.name()
                + " between " + from + " and " + to + ".";
        if (clamped) {
            message += " The requested range was clamped to the " + SchedulingClock.HORIZON_DAYS
                    + "-day scheduling horizon (" + data.anchorDate() + " to " + data.horizonEnd() + ").";
        }
        return Outcome.ok(slots, message);
    }

    // =================================================================== R5 Book Appointment

    public Outcome<AppointmentSnapshot> bookAppointment(String donorOrProspectId, String siteId, String slotId,
                                                        String phlebotomyTypeCode, String bookingSource,
                                                        String requestKey) {
        Outcome<AppointmentSnapshot> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();
        String source = bookingSource == null || bookingSource.isBlank()
                ? DEFAULT_BOOKING_SOURCE : bookingSource.trim();

        if (data.seed() == ScenarioSeed.TIMEOUT_BOOK) {
            sleepForTimeoutScenario();
        }

        if (data.seed() == ScenarioSeed.SLOT_TAKEN && data.slotTakenScenarioApplies(slotId)) {
            return Outcome.of(ResultCode.SLOT_TAKEN,
                    "Scenario Seed 'slot-taken' is active: slot " + slotId
                            + " has just been taken. Offer the donor the next available slot.");
        }

        SchedulingData.BookResult result =
                data.book(donorOrProspectId, siteId, slotId, phlebotomyTypeCode, source, requestKey);

        switch (result.code()) {
            case SchedulingData.BOOK_OK:
                LOG.info("Booked appointment {} for donor {} in slot {} (request key {})",
                        result.appointment().appointmentId(), donorOrProspectId, slotId, requestKey);
                return Outcome.ok(result.appointment(), "Appointment "
                        + result.appointment().confirmationId() + " is booked.");
            case SchedulingData.BOOK_DUPLICATE:
                LOG.info("Request key {} replayed; returning existing appointment {}",
                        requestKey, result.appointment().appointmentId());
                return Outcome.of(ResultCode.DUPLICATE_BOOKING,
                        "Request Key '" + requestKey + "' has already booked appointment "
                                + result.appointment().confirmationId()
                                + "; no second appointment was created.",
                        result.appointment());
            case SchedulingData.BOOK_SLOT_TAKEN:
                return Outcome.of(ResultCode.SLOT_TAKEN,
                        "Slot " + slotId + " has no seat left. Offer the donor another time.");
            case SchedulingData.BOOK_NOT_SCHEDULABLE:
                return Outcome.of(ResultCode.NOT_SCHEDULABLE, notSchedulableReason(data, donorOrProspectId,
                        phlebotomyTypeCode, slotId));
            case SchedulingData.BOOK_NOT_FOUND:
            default:
                return Outcome.notFound("No bookable slot matches donor '" + donorOrProspectId + "', site '"
                        + siteId + "', slot '" + slotId + "' and type '" + phlebotomyTypeCode + "'.");
        }
    }

    // =================================================================== R6 Get Donor Appointments

    public Outcome<List<AppointmentSnapshot>> getDonorAppointments(String donorOrProspectId) {
        Outcome<List<AppointmentSnapshot>> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();
        if (data.donor(donorOrProspectId) == null) {
            return Outcome.notFound(unknownDonor(donorOrProspectId));
        }
        List<AppointmentSnapshot> appointments =
                data.upcomingAppointments(donorOrProspectId, LocalDateTime.now(SchedulingClock.ZONE));
        return Outcome.ok(appointments, appointments.isEmpty()
                ? "This donor has no upcoming appointments."
                : appointments.size() + " upcoming appointment(s).");
    }

    // =================================================================== R7 Cancel Appointment

    public Outcome<AppointmentSnapshot> cancelAppointment(String appointmentId, String reason) {
        Outcome<AppointmentSnapshot> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        AppointmentSnapshot cancelled = dataSupplier.get().cancel(appointmentId, reason);
        if (cancelled == null) {
            return Outcome.notFound("No booked appointment with Appointment ID '" + appointmentId
                    + "'. It may already have been cancelled.");
        }
        LOG.info("Cancelled appointment {} (reason: {})", appointmentId,
                reason == null || reason.isBlank() ? "not given" : reason);
        return Outcome.ok(cancelled, "Appointment " + cancelled.confirmationId()
                + " is cancelled and the slot has been released.");
    }

    // =================================================================== R8 Get Donation Site By Code

    public Outcome<SiteRecord> getDonationSiteByCode(String driveOrSponsorCode, LocalDate date) {
        Outcome<SiteRecord> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SiteRecord site = dataSupplier.get().siteByCode(driveOrSponsorCode);
        if (site == null) {
            return Outcome.notFound("No drive or sponsor code '" + driveOrSponsorCode + "' is on file.");
        }
        if (date != null && !site.isOpenOn(date)) {
            return Outcome.notFound(site.name() + " (code " + site.driveCode() + ") is not running on "
                    + date + ".");
        }
        String message = site.openToPublic()
                ? site.name() + " is open to the public."
                : site.name() + " is a private drive and is not open to the public.";
        return Outcome.ok(site, message);
    }

    // =================================================================== R9 Get Scheduling Context

    public Outcome<DonorContextResult> getSchedulingContext(String donorOrProspectId) {
        Outcome<DonorContextResult> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();
        DonorRecord donor = data.donor(donorOrProspectId);
        if (donor == null) {
            return Outcome.notFound(unknownDonor(donorOrProspectId));
        }
        EligibilityRecord lastDonation = data.eligibility(donor.donorId(), donor.lastDonationTypeCode());
        List<AppointmentSnapshot> upcoming =
                data.upcomingAppointments(donor.donorId(), LocalDateTime.now(SchedulingClock.ZONE));
        List<SiteRecord> recent = data.recentSites(donor.donorId());
        DonorContextResult context = new DonorContextResult(donor, lastDonation, upcoming,
                recent == null ? List.of() : recent);
        return Outcome.ok(context, donor.firstName() + " " + donor.lastName() + ": "
                + upcoming.size() + " upcoming appointment(s), "
                + (recent == null ? 0 : recent.size()) + " recent site(s).");
    }

    // =================================================================== Setup

    /** The configured Mode — {@code stub} or {@code sdk}. */
    public String mode() {
        return attributes.getMode();
    }

    /** The configured Scenario Seed, exactly as the admin typed it. */
    public String configuredScenarioSeed() {
        return attributes.getScenarioSeed();
    }

    /** The current data set, for Test Connection / Health Check. Honours Mode and seed short-circuits. */
    public Outcome<SchedulingData> describeConnection() {
        Outcome<SchedulingData> blocked = blockedOutcome();
        if (blocked != null) {
            return blocked;
        }
        SchedulingData data = dataSupplier.get();
        return Outcome.ok(data, "Stub mode, Scenario Seed '" + data.seed().value()
                + "', data anchored on " + data.anchorDate() + " through " + data.horizonEnd() + ".");
    }

    // =================================================================== internals

    /**
     * The two connection-wide short-circuits every request honours, in order: a connection left on
     * {@code Mode = sdk} has nothing to call yet, and the {@code sdk-down} seed deliberately reports
     * the back end as unavailable.
     *
     * @return the outcome to return immediately, or {@code null} to carry on normally
     */
    private <T> Outcome<T> blockedOutcome() {
        if (!attributes.isStubMode()) {
            LOG.warn("Request rejected: Mode is '{}' but the Vitalant Scheduling SDK is not implemented yet.",
                    attributes.getMode());
            return Outcome.unavailable(SDK_MODE_MESSAGE);
        }
        if (attributes.effectiveScenarioSeed() == ScenarioSeed.SDK_DOWN) {
            return Outcome.unavailable(SDK_DOWN_MESSAGE);
        }
        return null;
    }

    private void sleepForTimeoutScenario() {
        LOG.info("Scenario Seed 'timeout-book' is active: sleeping {} ms before booking.",
                ScenarioSeed.TIMEOUT_BOOK_SLEEP_MILLIS);
        try {
            Thread.sleep(ScenarioSeed.TIMEOUT_BOOK_SLEEP_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOG.warn("timeout-book sleep was interrupted; booking immediately.");
        }
    }

    private static String notSchedulableReason(SchedulingData data, String donorId, String typeCode,
                                               String slotId) {
        EligibilityRecord eligibility = data.eligibility(donorId, typeCode);
        SlotSnapshot slot = data.slot(slotId);
        if (eligibility != null && EligibilityRecord.DEFERRAL_CLINICAL.equals(eligibility.deferralFlag())) {
            return "Donor " + donorId + " has a clinical deferral and cannot be scheduled here.";
        }
        if (eligibility != null && eligibility.eligibilityDate() != null) {
            return "Donor " + donorId + " is not eligible to give " + typeCode + " until "
                    + eligibility.eligibilityDate()
                    + (slot == null ? "." : ", which is after that slot on " + slot.slotStart().toLocalDate() + ".");
        }
        return "Donor " + donorId + " cannot be scheduled for that slot.";
    }

    private static String describeEligibility(EligibilityRecord eligibility, LocalDate today) {
        if (EligibilityRecord.DEFERRAL_CLINICAL.equals(eligibility.deferralFlag())) {
            return "Clinical deferral on file; hand the donor to an agent.";
        }
        if (eligibility.eligibilityDate() == null) {
            return "No previous donation of this type is on file.";
        }
        if (eligibility.eligibilityDate().isAfter(today)) {
            return "Eligible from " + eligibility.eligibilityDate() + ".";
        }
        return "Eligible now (since " + eligibility.eligibilityDate() + ").";
    }

    /**
     * Where distances are measured from: explicit coordinates win, then a known ZIP centroid, then a
     * known city. {@code null} means the caller gave nothing to measure from.
     */
    private static double[] resolveReferencePoint(Double latitude, Double longitude, String zip, String city) {
        if (latitude != null && longitude != null) {
            return new double[] {latitude, longitude};
        }
        double[] fromZip = ZipCentroids.forZip(zip);
        if (fromZip != null) {
            return fromZip;
        }
        if (zip != null && !zip.isBlank()) {
            // A ZIP was given but is not in the table — the caller gets the nearest-by-state fallback,
            // never a city-based point that would silently contradict the ZIP they asked for.
            return null;
        }
        return ZipCentroids.forCity(city);
    }

    /** Nearest first when distances exist; otherwise the stable, predictable Site ID order. */
    private static void sortSites(List<SiteResult> results) {
        boolean haveDistance = results.stream().anyMatch(r -> r.distanceMiles() != null);
        if (haveDistance) {
            results.sort(Comparator
                    .comparing((SiteResult r) -> r.distanceMiles() == null ? Double.MAX_VALUE : r.distanceMiles())
                    .thenComparing(r -> r.site().siteId()));
        } else {
            results.sort(Comparator.comparing(r -> r.site().siteId()));
        }
    }

    private static String unknownDonor(String donorOrProspectId) {
        return "No donor or prospect with ID '" + donorOrProspectId + "'.";
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate min(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static String trimDouble(double value) {
        return value == Math.floor(value)
                ? String.valueOf((long) value)
                : String.valueOf(value);
    }

    /** Lower-cased helper used by the Areas when echoing a code back in a message. */
    public static String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }
}
