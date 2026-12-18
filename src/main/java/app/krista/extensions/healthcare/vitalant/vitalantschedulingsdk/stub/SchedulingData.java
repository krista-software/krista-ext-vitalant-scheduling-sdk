package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * One built, self-consistent canned data set plus the live booking state layered on top of it.
 *
 * <p><b>Thread safety.</b> Everything mutable — slot {@code booked} counters, the appointment maps,
 * and the {@code slot-taken} trip set — is guarded by a single {@link ReadWriteLock} owned here.
 * Reads take the read lock and return immutable snapshots; {@link #book} and {@link #cancel} take
 * the write lock so the capacity check and the increment are one atomic step. That is what makes
 * two conversations racing for the last seat in a slot produce exactly one booking and one
 * {@code SLOT_TAKEN}.
 */
public final class SchedulingData {

    /** Result codes {@link #book} can return. */
    public static final String BOOK_OK = "OK";
    public static final String BOOK_DUPLICATE = "DUPLICATE_BOOKING";
    public static final String BOOK_SLOT_TAKEN = "SLOT_TAKEN";
    public static final String BOOK_NOT_FOUND = "NOT_FOUND";
    public static final String BOOK_NOT_SCHEDULABLE = "NOT_SCHEDULABLE";

    private final ScenarioSeed seed;
    private final LocalDate anchorDate;

    private final Map<String, SiteRecord> sitesById;
    private final Map<String, SiteRecord> sitesByCode;
    private final Map<String, DonorRecord> donorsById;
    private final Map<String, SlotRecord> slotsById;
    private final Map<String, List<SlotRecord>> slotIndex;

    private final Map<String, AppointmentRecord> appointmentsById = new LinkedHashMap<>();
    private final Map<String, AppointmentRecord> appointmentsByRequestKey = new HashMap<>();
    private final Set<String> slotTakenTripped = new HashSet<>();

    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    private final AtomicLong sequence = new AtomicLong();

    SchedulingData(ScenarioSeed seed, LocalDate anchorDate, Map<String, SiteRecord> sitesById,
                   Map<String, SiteRecord> sitesByCode, Map<String, DonorRecord> donorsById,
                   Map<String, SlotRecord> slotsById, Map<String, List<SlotRecord>> slotIndex) {
        this.seed = seed;
        this.anchorDate = anchorDate;
        this.sitesById = sitesById;
        this.sitesByCode = sitesByCode;
        this.donorsById = donorsById;
        this.slotsById = slotsById;
        this.slotIndex = slotIndex;
    }

    // ------------------------------------------------------------------ identity

    public ScenarioSeed seed() {
        return seed;
    }

    /** The date the data set was generated for; everything is relative to this. */
    public LocalDate anchorDate() {
        return anchorDate;
    }

    public LocalDate horizonEnd() {
        return SchedulingClock.horizonEnd(anchorDate);
    }

    // ------------------------------------------------------------------ sites

    /** Every site, in canned-data order (fixed centres first, then mobile drives). */
    public List<SiteRecord> allSites() {
        return List.copyOf(sitesById.values());
    }

    public SiteRecord site(String siteId) {
        return siteId == null ? null : sitesById.get(siteId.trim().toUpperCase(Locale.ROOT));
    }

    /** Looks a mobile drive up by its spoken drive or sponsor code, case-insensitively. */
    public SiteRecord siteByCode(String code) {
        return code == null || code.isBlank() ? null : sitesByCode.get(code.trim().toUpperCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------ donors

    public DonorRecord donor(String donorId) {
        return donorId == null ? null : donorsById.get(donorId.trim().toUpperCase(Locale.ROOT));
    }

    /** The donors' recent sites, most recent first, already capped at 3. {@code null} if unknown donor. */
    public List<SiteRecord> recentSites(String donorId) {
        DonorRecord donor = donor(donorId);
        if (donor == null) {
            return null;
        }
        List<SiteRecord> sites = new ArrayList<>();
        for (String siteId : donor.recentSiteIds()) {
            SiteRecord found = site(siteId);
            if (found != null) {
                sites.add(found);
            }
        }
        return sites;
    }

    /**
     * Eligibility for a donor and phlebotomy type. {@code null} when the donor is unknown.
     * A clinically deferred donor is {@code Clinical} for every type.
     */
    public EligibilityRecord eligibility(String donorId, String typeCode) {
        DonorRecord donor = donor(donorId);
        if (donor == null) {
            return null;
        }
        PhlebotomyType type = PhlebotomyType.fromCode(typeCode);
        String resolvedCode = type != null ? type.code()
                : (typeCode == null ? null : typeCode.trim().toUpperCase(Locale.ROOT));

        LocalDate eligibilityDate = null;
        if (donor.lastDonationDate() != null && type != null) {
            eligibilityDate = donor.lastDonationDate().plusDays(type.intervalDays());
        }

        String deferral;
        if (donor.clinicalDeferral()) {
            deferral = EligibilityRecord.DEFERRAL_CLINICAL;
        } else if (eligibilityDate != null && eligibilityDate.isAfter(anchorDate)) {
            deferral = EligibilityRecord.DEFERRAL_DATE_BASED;
        } else {
            deferral = EligibilityRecord.DEFERRAL_NONE;
        }

        return new EligibilityRecord(donor.donorId(), resolvedCode, eligibilityDate, deferral,
                donor.lastDonationDate(), donor.lastDonationSiteId(), donor.lastDonationTypeCode());
    }

    // ------------------------------------------------------------------ slots

    /**
     * Every slot for a site and type across {@code [from, to]}, ordered by start time.
     *
     * @param onlyAvailable when true, full slots are excluded (what {@code Get Time Slots} returns)
     */
    public List<SlotSnapshot> slots(String siteId, String typeCode, LocalDate from, LocalDate to,
                                    boolean onlyAvailable) {
        List<SlotSnapshot> result = new ArrayList<>();
        if (siteId == null || typeCode == null || from == null || to == null || from.isAfter(to)) {
            return result;
        }
        lock.readLock().lock();
        try {
            for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
                List<SlotRecord> daySlots = slotIndex.get(indexKey(siteId, typeCode, day));
                if (daySlots == null) {
                    continue;
                }
                for (SlotRecord slot : daySlots) {
                    if (!onlyAvailable || slot.available()) {
                        result.add(SlotSnapshot.of(slot));
                    }
                }
            }
        } finally {
            lock.readLock().unlock();
        }
        result.sort(Comparator.comparing(SlotSnapshot::slotStart).thenComparing(SlotSnapshot::slotId));
        return result;
    }

    public SlotSnapshot slot(String slotId) {
        if (slotId == null || slotId.isBlank()) {
            return null;
        }
        lock.readLock().lock();
        try {
            SlotRecord slot = slotsById.get(slotId.trim());
            return slot == null ? null : SlotSnapshot.of(slot);
        } finally {
            lock.readLock().unlock();
        }
    }

    // ------------------------------------------------------------------ appointments

    /** Upcoming, still-booked appointments for a donor, earliest first. */
    public List<AppointmentSnapshot> upcomingAppointments(String donorId, LocalDateTime now) {
        List<AppointmentSnapshot> result = new ArrayList<>();
        if (donorId == null) {
            return result;
        }
        String normalized = donorId.trim().toUpperCase(Locale.ROOT);
        lock.readLock().lock();
        try {
            for (AppointmentRecord record : appointmentsById.values()) {
                if (record.isBooked()
                        && record.donorId().equalsIgnoreCase(normalized)
                        && !record.slotStart().isBefore(now)) {
                    result.add(AppointmentSnapshot.of(record));
                }
            }
        } finally {
            lock.readLock().unlock();
        }
        result.sort(Comparator.comparing(AppointmentSnapshot::slotStart));
        return result;
    }

    public AppointmentSnapshot appointment(String appointmentId) {
        if (appointmentId == null || appointmentId.isBlank()) {
            return null;
        }
        lock.readLock().lock();
        try {
            AppointmentRecord record = appointmentsById.get(appointmentId.trim());
            return record == null ? null : AppointmentSnapshot.of(record);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * The {@code slot-taken} scenario, per Slot ID.
     *
     * <p>The first Slot ID anyone tries to book on this connection becomes "the taken slot": that
     * Slot ID keeps answering {@code SLOT_TAKEN} however often it is retried, which is what makes it
     * behave like a genuinely taken slot. Every OTHER Slot ID books normally — so the conversation's
     * recovery path ("that one has just gone, shall I try 09:15?") succeeds on the next slot
     * offered, exactly as the build request describes: SLOT_TAKEN once, then OK on the next Slot ID.
     *
     * @return true when this Slot ID should answer {@code SLOT_TAKEN}
     */
    public boolean slotTakenScenarioApplies(String slotId) {
        if (slotId == null || slotId.isBlank()) {
            return false;
        }
        String candidate = slotId.trim();
        lock.writeLock().lock();
        try {
            if (slotTakenTripped.isEmpty()) {
                slotTakenTripped.add(candidate);
                return true;
            }
            return slotTakenTripped.contains(candidate);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** The outcome of a booking attempt: a result code plus the appointment when there is one. */
    public record BookResult(String code, AppointmentSnapshot appointment) {
    }

    /**
     * Books a slot, idempotently on {@code requestKey}.
     *
     * <p>Replaying a Request Key returns the SAME appointment with {@code DUPLICATE_BOOKING} and
     * books nothing further. A different Request Key against a slot that has no seat left returns
     * {@code SLOT_TAKEN}.
     */
    public BookResult book(String donorId, String siteId, String slotId, String typeCode,
                           String bookingSource, String requestKey) {
        lock.writeLock().lock();
        try {
            AppointmentRecord existing = appointmentsByRequestKey.get(requestKey.trim());
            if (existing != null) {
                return new BookResult(BOOK_DUPLICATE, AppointmentSnapshot.of(existing));
            }

            DonorRecord donor = donorsById.get(donorId.trim().toUpperCase(Locale.ROOT));
            if (donor == null) {
                return new BookResult(BOOK_NOT_FOUND, null);
            }
            SiteRecord site = sitesById.get(siteId.trim().toUpperCase(Locale.ROOT));
            if (site == null) {
                return new BookResult(BOOK_NOT_FOUND, null);
            }
            SlotRecord slot = slotsById.get(slotId.trim());
            if (slot == null || !slot.siteId().equals(site.siteId())) {
                return new BookResult(BOOK_NOT_FOUND, null);
            }
            PhlebotomyType type = PhlebotomyType.fromCode(typeCode);
            if (type == null || !slot.phlebotomyTypeCode().equals(type.code())) {
                return new BookResult(BOOK_NOT_FOUND, null);
            }

            EligibilityRecord eligibility = eligibilityUnlocked(donor, type);
            if (!eligibility.eligibleOn(slot.date())) {
                return new BookResult(BOOK_NOT_SCHEDULABLE, null);
            }

            if (!slot.available()) {
                return new BookResult(BOOK_SLOT_TAKEN, null);
            }

            slot.incrementBooked();
            long next = sequence.incrementAndGet();
            AppointmentRecord created = new AppointmentRecord(
                    String.format("APPT-%06d", next),
                    String.format("VTL-%06d", next),
                    donor.donorId(), site.siteId(), site.name(), slot.slotId(), slot.slotStart(),
                    type.code(), AppointmentRecord.STATUS_BOOKED, bookingSource, requestKey.trim(),
                    System.currentTimeMillis());
            appointmentsById.put(created.appointmentId(), created);
            appointmentsByRequestKey.put(created.requestKey(), created);
            return new BookResult(BOOK_OK, AppointmentSnapshot.of(created));
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Cancels a booked appointment and frees its seat. Returns {@code null} when the appointment is
     * unknown or is no longer in {@code Booked} status — both map to {@code NOT_FOUND}.
     */
    public AppointmentSnapshot cancel(String appointmentId, String reason) {
        lock.writeLock().lock();
        try {
            AppointmentRecord record = appointmentsById.get(appointmentId.trim());
            if (record == null || !record.isBooked()) {
                return null;
            }
            SlotRecord slot = slotsById.get(record.slotId());
            if (slot != null) {
                slot.decrementBooked();
            }
            record.cancel(reason);
            appointmentsByRequestKey.remove(record.requestKey());
            return AppointmentSnapshot.of(record);
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ------------------------------------------------------------------ build-time helpers

    /** Used by {@link StubDataFactory} only, before the data set is published to any caller. */
    void seedAppointment(AppointmentRecord record) {
        appointmentsById.put(record.appointmentId(), record);
        appointmentsByRequestKey.put(record.requestKey(), record);
    }

    static String indexKey(String siteId, String typeCode, LocalDate day) {
        return siteId.trim().toUpperCase(Locale.ROOT) + '|'
                + typeCode.trim().toUpperCase(Locale.ROOT) + '|' + day;
    }

    /** Counts, for Health Check. */
    public Map<String, Integer> inventory() {
        lock.readLock().lock();
        try {
            Map<String, Integer> counts = new LinkedHashMap<>();
            counts.put("sites", sitesById.size());
            counts.put("donors", donorsById.size());
            counts.put("slots", slotsById.size());
            counts.put("appointments", appointmentsById.size());
            return Collections.unmodifiableMap(counts);
        } finally {
            lock.readLock().unlock();
        }
    }

    private EligibilityRecord eligibilityUnlocked(DonorRecord donor, PhlebotomyType type) {
        LocalDate eligibilityDate = donor.lastDonationDate() == null
                ? null : donor.lastDonationDate().plusDays(type.intervalDays());
        String deferral;
        if (donor.clinicalDeferral()) {
            deferral = EligibilityRecord.DEFERRAL_CLINICAL;
        } else if (eligibilityDate != null && eligibilityDate.isAfter(anchorDate)) {
            deferral = EligibilityRecord.DEFERRAL_DATE_BASED;
        } else {
            deferral = EligibilityRecord.DEFERRAL_NONE;
        }
        return new EligibilityRecord(donor.donorId(), type.code(), eligibilityDate, deferral,
                donor.lastDonationDate(), donor.lastDonationSiteId(), donor.lastDonationTypeCode());
    }
}
