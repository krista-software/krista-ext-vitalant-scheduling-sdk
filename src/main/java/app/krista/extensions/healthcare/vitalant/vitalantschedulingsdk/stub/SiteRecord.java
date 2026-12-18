package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A donation site in the canned data set — either a permanent centre ({@code Fixed}) or a one-day
 * mobile drive ({@code Mobile}). Immutable; the mutable booking state lives on {@link SlotRecord}.
 */
public final class SiteRecord {

    public static final String TYPE_FIXED = "Fixed";
    public static final String TYPE_MOBILE = "Mobile";

    private final String siteId;
    private final String name;
    private final String siteType;
    private final String address;
    private final String city;
    private final String state;
    private final String zip;
    private final double latitude;
    private final double longitude;
    private final boolean openToPublic;
    private final List<String> phlebotomyTypesOffered;
    private final String driveCode;
    private final String sponsor;
    private final LocalTime openTime;
    private final LocalTime closeTime;
    private final Set<DayOfWeek> closedDays;
    private final LocalDate driveDate;

    private SiteRecord(String siteId, String name, String siteType, String address, String city, String state,
                       String zip, double latitude, double longitude, boolean openToPublic,
                       List<String> phlebotomyTypesOffered, String driveCode, String sponsor,
                       LocalTime openTime, LocalTime closeTime, Set<DayOfWeek> closedDays, LocalDate driveDate) {
        this.siteId = siteId;
        this.name = name;
        this.siteType = siteType;
        this.address = address;
        this.city = city;
        this.state = state;
        this.zip = zip;
        this.latitude = latitude;
        this.longitude = longitude;
        this.openToPublic = openToPublic;
        this.phlebotomyTypesOffered = List.copyOf(phlebotomyTypesOffered);
        this.driveCode = driveCode;
        this.sponsor = sponsor;
        this.openTime = openTime;
        this.closeTime = closeTime;
        this.closedDays = closedDays.isEmpty()
                ? Collections.emptySet() : Collections.unmodifiableSet(EnumSet.copyOf(closedDays));
        this.driveDate = driveDate;
    }

    /** A permanent donation centre, open every day except {@code closedDays}. */
    public static SiteRecord fixed(String siteId, String name, String address, String city, String state, String zip,
                                   double latitude, double longitude, List<String> typesOffered,
                                   LocalTime openTime, LocalTime closeTime, Set<DayOfWeek> closedDays) {
        return new SiteRecord(siteId, name, TYPE_FIXED, address, city, state, zip, latitude, longitude,
                true, typesOffered, null, null, openTime, closeTime, closedDays, null);
    }

    /** A mobile drive that runs on exactly one day. */
    public static SiteRecord mobile(String siteId, String name, String address, String city, String state, String zip,
                                    double latitude, double longitude, boolean openToPublic, List<String> typesOffered,
                                    String driveCode, String sponsor, LocalDate driveDate,
                                    LocalTime openTime, LocalTime closeTime) {
        return new SiteRecord(siteId, name, TYPE_MOBILE, address, city, state, zip, latitude, longitude,
                openToPublic, typesOffered, driveCode, sponsor, openTime, closeTime,
                Collections.emptySet(), driveDate);
    }

    public String siteId() { return siteId; }
    public String name() { return name; }
    public String siteType() { return siteType; }
    public String address() { return address; }
    public String city() { return city; }
    public String state() { return state; }
    public String zip() { return zip; }
    public double latitude() { return latitude; }
    public double longitude() { return longitude; }
    public boolean openToPublic() { return openToPublic; }
    public List<String> phlebotomyTypesOffered() { return phlebotomyTypesOffered; }
    public String driveCode() { return driveCode; }
    public String sponsor() { return sponsor; }
    public LocalTime openTime() { return openTime; }
    public LocalTime closeTime() { return closeTime; }
    public Set<DayOfWeek> closedDays() { return closedDays; }
    public LocalDate driveDate() { return driveDate; }

    public boolean isMobile() {
        return TYPE_MOBILE.equals(siteType);
    }

    /** True when the site offers the given phlebotomy type code (case-insensitive). */
    public boolean offers(String typeCode) {
        if (typeCode == null || typeCode.isBlank()) {
            return true;
        }
        String normalized = typeCode.trim().toUpperCase(Locale.ROOT);
        return phlebotomyTypesOffered.contains(normalized);
    }

    /**
     * Whether the site is open on {@code date}. A mobile drive is open only on its single drive date;
     * a fixed centre is open every day that is not in {@link #closedDays()} — Sundays for all of them,
     * and Wednesdays as well for FS-MESA.
     */
    public boolean isOpenOn(LocalDate date) {
        if (date == null) {
            return false;
        }
        if (isMobile()) {
            return date.equals(driveDate);
        }
        return !closedDays.contains(date.getDayOfWeek());
    }

    /** Every day in {@code [from, to]} (inclusive) on which the site is open. */
    public List<LocalDate> operatingDaysBetween(LocalDate from, LocalDate to) {
        List<LocalDate> days = new ArrayList<>();
        if (from == null || to == null || from.isAfter(to)) {
            return days;
        }
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            if (isOpenOn(day)) {
                days.add(day);
            }
        }
        return days;
    }

    /** The first day on or after {@code from} on which the site is open, or {@code null} within {@code limit} days. */
    public LocalDate nextOperatingDayOnOrAfter(LocalDate from, int limitDays) {
        LocalDate day = from;
        for (int i = 0; i < limitDays; i++) {
            if (isOpenOn(day)) {
                return day;
            }
            day = day.plusDays(1);
        }
        return null;
    }
}
