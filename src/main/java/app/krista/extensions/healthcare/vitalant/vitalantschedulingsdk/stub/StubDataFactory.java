package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Builds the canned data set, deterministically, relative to a given "today".
 *
 * <p>Everything the build request specifies lives here and nowhere else: the five donors, the six
 * fixed donation centres, the four mobile drives, the 15-minute slot grid, and the three hand-placed
 * availability exceptions that make the Phase 2 conversation branches reachable. Regenerating for a
 * different "today" shifts the whole picture forward, so a demo recorded in December still works in
 * March.
 *
 * <h2>Where the generator had to decide something the build request left open</h2>
 * <ul>
 *   <li><b>Mobile-drive hours.</b> Only MD-GLENDALE-HS had stated hours (09:00-14:00). The other
 *       three were chosen to spread across morning, midday and afternoon so the AM / midday / PM
 *       conversation branch works at a drive as well as at FS-TEMPE.</li>
 *   <li><b>MD-ACME-PRIVATE's phlebotomy types.</b> Not stated; set to {@code WB}. The private-drive
 *       branch keys off {@code Open To Public = false}, not the type list.</li>
 *   <li><b>Dated exceptions that land on a closed day.</b> "3 days out" and "9 days out" are
 *       resolved to the next day the site is actually open, so the FS-SCOTTSDALE first-free-slot and
 *       James Carter's existing appointment never silently vanish because the arithmetic landed on a
 *       Sunday.</li>
 *   <li><b>Street addresses</b> are plausible placeholders for a stub, not Vitalant's real ones.</li>
 * </ul>
 */
public final class StubDataFactory {

    /** Every slot in the canned data set holds this many donors. */
    public static final int SLOT_CAPACITY = 2;

    /** Slot grid granularity. */
    public static final int SLOT_MINUTES = 15;

    private static final DateTimeFormatter SLOT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.ROOT);
    private static final DateTimeFormatter SLOT_TIME = DateTimeFormatter.ofPattern("HHmm", Locale.ROOT);

    private static final LocalTime FIXED_OPEN = LocalTime.of(7, 0);
    private static final LocalTime FIXED_CLOSE = LocalTime.of(19, 0);

    /** The Request Key the pre-seeded D-1002 appointment was "booked" with. */
    public static final String SEEDED_REQUEST_KEY = "SEED-D-1002-PLT";

    private StubDataFactory() {
    }

    /** Builds a fresh, fully populated data set for {@code today} under {@code seed}. */
    public static SchedulingData build(ScenarioSeed seed, LocalDate today) {
        LocalDate horizonEnd = SchedulingClock.horizonEnd(today);

        Map<String, SiteRecord> sitesById = new LinkedHashMap<>();
        for (SiteRecord site : fixedSites()) {
            sitesById.put(site.siteId(), site);
        }
        for (SiteRecord site : mobileDrives(today)) {
            sitesById.put(site.siteId(), site);
        }

        Map<String, SiteRecord> sitesByCode = new LinkedHashMap<>();
        for (SiteRecord site : sitesById.values()) {
            if (site.driveCode() != null && !site.driveCode().isBlank()) {
                sitesByCode.put(site.driveCode().toUpperCase(Locale.ROOT), site);
            }
            if (site.sponsor() != null && !site.sponsor().isBlank()) {
                sitesByCode.putIfAbsent(site.sponsor().toUpperCase(Locale.ROOT), site);
            }
        }

        Map<String, SlotRecord> slotsById = new LinkedHashMap<>();
        Map<String, List<SlotRecord>> slotIndex = new LinkedHashMap<>();
        for (SiteRecord site : sitesById.values()) {
            generateSlots(site, today, horizonEnd, slotsById, slotIndex);
        }

        applyScottsdaleFirstFreeSlot(sitesById, slotsById, today);
        applyTempeExceptions(slotsById, today);

        Map<String, DonorRecord> donorsById = new LinkedHashMap<>();
        for (DonorRecord donor : donors(today)) {
            donorsById.put(donor.donorId(), donor);
        }

        SchedulingData data = new SchedulingData(seed, today, sitesById, sitesByCode, donorsById,
                slotsById, slotIndex);

        seedJamesCarterAppointment(data, sitesById, slotsById, today);
        return data;
    }

    // ------------------------------------------------------------------ sites

    private static List<SiteRecord> fixedSites() {
        List<String> allTypes = PhlebotomyType.allCodes();
        Set<DayOfWeek> sundayOnly = EnumSet.of(DayOfWeek.SUNDAY);
        Set<DayOfWeek> sundayAndWednesday = EnumSet.of(DayOfWeek.SUNDAY, DayOfWeek.WEDNESDAY);

        List<SiteRecord> sites = new ArrayList<>();
        sites.add(SiteRecord.fixed("FS-SCOTTSDALE", "Vitalant Scottsdale Donation Center",
                "7301 E Second St", "Scottsdale", "AZ", "85251", 33.4942d, -111.9261d,
                allTypes, FIXED_OPEN, FIXED_CLOSE, sundayOnly));
        sites.add(SiteRecord.fixed("FS-PHOENIX-CENTRAL", "Vitalant Phoenix Central Donation Center",
                "1200 N Central Ave", "Phoenix", "AZ", "85004", 33.4537d, -112.0712d,
                allTypes, FIXED_OPEN, FIXED_CLOSE, sundayOnly));
        sites.add(SiteRecord.fixed("FS-TEMPE", "Vitalant Tempe Donation Center",
                "1840 E Broadway Rd", "Tempe", "AZ", "85281", 33.4255d, -111.9400d,
                allTypes, FIXED_OPEN, FIXED_CLOSE, sundayOnly));
        // FS-GLENDALE offers whole blood and Power Red only.
        sites.add(SiteRecord.fixed("FS-GLENDALE", "Vitalant Glendale Donation Center",
                "5800 W Glenn Dr", "Glendale", "AZ", "85301", 33.5387d, -112.1860d,
                List.of(PhlebotomyType.WB.code(), PhlebotomyType.PR.code()),
                FIXED_OPEN, FIXED_CLOSE, sundayOnly));
        sites.add(SiteRecord.fixed("FS-TUCSON", "Vitalant Tucson Donation Center",
                "4954 E Grant Rd", "Tucson", "AZ", "85711", 32.2130d, -110.8800d,
                allTypes, FIXED_OPEN, FIXED_CLOSE, sundayOnly));
        // FS-MESA is also closed Wednesdays — the "is the site open that date?" branch.
        sites.add(SiteRecord.fixed("FS-MESA", "Vitalant Mesa Donation Center",
                "1337 S Gilbert Rd", "Mesa", "AZ", "85201", 33.4350d, -111.8400d,
                allTypes, FIXED_OPEN, FIXED_CLOSE, sundayAndWednesday));
        return sites;
    }

    private static List<SiteRecord> mobileDrives(LocalDate today) {
        List<SiteRecord> drives = new ArrayList<>();
        drives.add(SiteRecord.mobile("MD-GLENDALE-HS", "Glendale High School Blood Drive",
                "6216 W Glendale Ave", "Glendale", "AZ", "85301", 33.5387d, -112.1860d,
                true, List.of(PhlebotomyType.WB.code(), PhlebotomyType.PR.code()),
                "GLENHS", "Glendale High School", today.plusDays(8),
                LocalTime.of(9, 0), LocalTime.of(14, 0)));
        drives.add(SiteRecord.mobile("MD-ASU-TEMPE", "ASU Tempe Campus Blood Drive",
                "1290 S Normal Ave", "Tempe", "AZ", "85281", 33.4255d, -111.9400d,
                true, List.of(PhlebotomyType.WB.code()),
                "ASU26", "Arizona State University", today.plusDays(3),
                LocalTime.of(10, 0), LocalTime.of(16, 0)));
        // Open To Public = false — drives the "that code is a private drive, hand to an agent" branch.
        drives.add(SiteRecord.mobile("MD-ACME-PRIVATE", "Acme Corporation Employee Blood Drive",
                "455 N 3rd St", "Phoenix", "AZ", "85004", 33.4537d, -112.0712d,
                false, List.of(PhlebotomyType.WB.code()),
                "ACME", "Acme Corporation", today.plusDays(5),
                LocalTime.of(9, 0), LocalTime.of(15, 0)));
        drives.add(SiteRecord.mobile("MD-TUCSON-MALL", "Tucson Mall Community Blood Drive",
                "4500 N Oracle Rd", "Tucson", "AZ", "85711", 32.2130d, -110.8800d,
                true, List.of(PhlebotomyType.WB.code(), PhlebotomyType.PR.code()),
                "TMALL", "Tucson Mall", today.plusDays(12),
                LocalTime.of(11, 0), LocalTime.of(17, 0)));
        return drives;
    }

    // ------------------------------------------------------------------ donors

    private static List<DonorRecord> donors(LocalDate today) {
        List<DonorRecord> donors = new ArrayList<>();
        // Eligible today, no appointment — the "no appointment booked" greeting + last-site offer.
        donors.add(new DonorRecord("D-1001", "Maria", "Lopez", "85251", "es",
                today.minusDays(70), "FS-SCOTTSDALE", PhlebotomyType.WB.code(), false,
                List.of("FS-SCOTTSDALE")));
        // Eligible in 2 days, one upcoming appointment — the modify / cancel path.
        donors.add(new DonorRecord("D-1002", "James", "Carter", "85004", "en",
                today.minusDays(5), "FS-PHOENIX-CENTRAL", PhlebotomyType.PLT.code(), false,
                List.of("FS-PHOENIX-CENTRAL")));
        // Eligibility date 36 days out, past the 21-day horizon — the "not yet eligible" path.
        donors.add(new DonorRecord("D-1003", "Ana", "Ruiz", "85301", "en",
                today.minusDays(20), "MD-GLENDALE-HS", PhlebotomyType.WB.code(), false,
                List.of("MD-GLENDALE-HS")));
        // Clinically deferred — hand to an agent.
        donors.add(new DonorRecord("D-1004", "Robert", "King", "85711", "en",
                today.minusDays(60), "FS-TUCSON", PhlebotomyType.WB.code(), true,
                List.of("FS-TUCSON")));
        // Eligible, no appointment — the nearest-site and AM / midday / PM path.
        donors.add(new DonorRecord("D-1005", "Lin", "Chen", "85281", "en",
                today.minusDays(40), "FS-TEMPE", PhlebotomyType.PLS.code(), false,
                List.of("FS-TEMPE")));
        return donors;
    }

    // ------------------------------------------------------------------ slot grid

    private static void generateSlots(SiteRecord site, LocalDate from, LocalDate to,
                                      Map<String, SlotRecord> slotsById,
                                      Map<String, List<SlotRecord>> slotIndex) {
        for (LocalDate day : site.operatingDaysBetween(from, to)) {
            for (String typeCode : site.phlebotomyTypesOffered()) {
                List<SlotRecord> daySlots = new ArrayList<>();
                LocalTime start = site.openTime();
                while (!start.plusMinutes(SLOT_MINUTES).isAfter(site.closeTime())) {
                    LocalDateTime slotStart = LocalDateTime.of(day, start);
                    SlotRecord slot = new SlotRecord(
                            slotId(site.siteId(), slotStart, typeCode),
                            site.siteId(), typeCode, slotStart, slotStart.plusMinutes(SLOT_MINUTES),
                            SLOT_CAPACITY, 0, readsAsHighUtilisation(site, start));
                    daySlots.add(slot);
                    slotsById.put(slot.slotId(), slot);
                    start = start.plusMinutes(SLOT_MINUTES);
                }
                slotIndex.put(SchedulingData.indexKey(site.siteId(), typeCode, day), daySlots);
            }
        }
    }

    /**
     * FS-TEMPE's 15:00-17:00 window always reads {@code Utilisation Flag = High}, even while seats
     * remain, so the conversation can steer a caller away from the busy part of the afternoon.
     */
    private static boolean readsAsHighUtilisation(SiteRecord site, LocalTime start) {
        return "FS-TEMPE".equals(site.siteId())
                && !start.isBefore(LocalTime.of(15, 0))
                && start.isBefore(LocalTime.of(17, 0));
    }

    /** {@code SL-FS-SCOTTSDALE-20261221-0900-WB} — stable, readable, and safe to say out loud. */
    public static String slotId(String siteId, LocalDateTime start, String typeCode) {
        return "SL-" + siteId + '-' + start.toLocalDate().format(SLOT_DATE)
                + '-' + start.toLocalTime().format(SLOT_TIME) + '-' + typeCode;
    }

    // ------------------------------------------------------------------ hand-placed exceptions

    /**
     * FS-SCOTTSDALE: the first open whole-blood slot is 3 days out at 09:00; everything before that
     * is fully booked. Drives the "closest appointment is within 5 days" offer.
     */
    private static void applyScottsdaleFirstFreeSlot(Map<String, SiteRecord> sites,
                                                     Map<String, SlotRecord> slotsById, LocalDate today) {
        SiteRecord site = sites.get("FS-SCOTTSDALE");
        if (site == null) {
            return;
        }
        LocalDate targetDay = site.nextOperatingDayOnOrAfter(today.plusDays(3), SchedulingClock.HORIZON_DAYS);
        if (targetDay == null) {
            return;
        }
        LocalDateTime firstFree = LocalDateTime.of(targetDay, LocalTime.of(9, 0));
        for (SlotRecord slot : slotsById.values()) {
            if (slot.siteId().equals("FS-SCOTTSDALE")
                    && slot.phlebotomyTypeCode().equals(PhlebotomyType.WB.code())
                    && slot.slotStart().isBefore(firstFree)) {
                fill(slot);
            }
        }
    }

    /**
     * FS-TEMPE: tomorrow 10:00-12:00 is fully booked — the "that time isn't available, shall I look
     * at the morning, midday or the afternoon?" path. (The 15:00-17:00 High utilisation flag is set
     * at generation time by {@link #readsAsHighUtilisation}, since it is a property of the slot
     * rather than a booking.)
     */
    private static void applyTempeExceptions(Map<String, SlotRecord> slotsById, LocalDate today) {
        LocalDate tomorrow = today.plusDays(1);
        LocalTime bookedFrom = LocalTime.of(10, 0);
        LocalTime bookedTo = LocalTime.of(12, 0);
        for (SlotRecord slot : slotsById.values()) {
            if (!slot.siteId().equals("FS-TEMPE")) {
                continue;
            }
            LocalTime at = slot.slotStart().toLocalTime();
            if (slot.date().equals(tomorrow) && !at.isBefore(bookedFrom) && at.isBefore(bookedTo)) {
                fill(slot);
            }
        }
    }

    /** Marks a slot full without going through the booking path (canned data, not a real booking). */
    private static void fill(SlotRecord slot) {
        while (slot.available()) {
            slot.incrementBooked();
        }
    }

    /**
     * James Carter (D-1002) already has a 10:30 platelet appointment about 9 days out at
     * FS-PHOENIX-CENTRAL, and that slot reads {@code Booked = 2}. If day 9 lands on a day the centre
     * is closed, the appointment moves to the next open day rather than disappearing.
     */
    private static void seedJamesCarterAppointment(SchedulingData data, Map<String, SiteRecord> sites,
                                                   Map<String, SlotRecord> slotsById, LocalDate today) {
        SiteRecord site = sites.get("FS-PHOENIX-CENTRAL");
        if (site == null) {
            return;
        }
        LocalDate day = site.nextOperatingDayOnOrAfter(today.plusDays(9), SchedulingClock.HORIZON_DAYS);
        if (day == null) {
            return;
        }
        LocalDateTime start = LocalDateTime.of(day, LocalTime.of(10, 30));
        SlotRecord slot = slotsById.get(slotId("FS-PHOENIX-CENTRAL", start, PhlebotomyType.PLT.code()));
        if (slot == null) {
            return;
        }
        fill(slot);
        data.seedAppointment(new AppointmentRecord(
                "APPT-SEED-1002", "VTL-100201", "D-1002", site.siteId(), site.name(), slot.slotId(),
                start, PhlebotomyType.PLT.code(), AppointmentRecord.STATUS_BOOKED,
                "Krista Voice", SEEDED_REQUEST_KEY,
                SchedulingClock.toEpochMillis(today.minusDays(2).atTime(9, 15))));
    }
}
