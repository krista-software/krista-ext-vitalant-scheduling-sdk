package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.DonationSite;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SiteResult;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Stateless {@link SiteRecord} to {@link DonationSite} transformer. null-in to null-out. */
public final class DonationSiteTransformer {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT);

    private DonationSiteTransformer() {
    }

    /**
     * @param distanceMiles the distance for this particular search, or {@code null} when the caller
     *                      gave nothing to measure from
     * @param today         the anchor date; {@code Operating Days} covers the 21 days from here
     */
    public static DonationSite transform(SiteRecord site, Double distanceMiles, LocalDate today) {
        if (site == null) {
            return null;
        }
        DonationSite e = new DonationSite();
        e.siteId = site.siteId();
        e.name = site.name();
        e.siteType = site.siteType();
        e.address = site.address();
        e.city = site.city();
        e.state = site.state();
        e.zip = site.zip();
        e.latitude = site.latitude();
        e.longitude = site.longitude();
        e.openToPublic = site.openToPublic();
        e.phlebotomyTypesOffered = List.copyOf(site.phlebotomyTypesOffered());
        e.driveCode = site.driveCode();
        e.sponsor = site.sponsor();
        e.operatingDays = operatingDays(site, today);
        e.openTime = site.openTime().format(HH_MM);
        e.closeTime = site.closeTime().format(HH_MM);
        e.distanceMiles = distanceMiles;
        return e;
    }

    public static DonationSite transform(SiteRecord site, LocalDate today) {
        return transform(site, null, today);
    }

    public static List<DonationSite> transformSites(List<SiteRecord> sites, LocalDate today) {
        List<DonationSite> out = new ArrayList<>();
        if (sites == null) {
            return out;
        }
        for (SiteRecord site : sites) {
            DonationSite transformed = transform(site, null, today);
            if (transformed != null) {
                out.add(transformed);
            }
        }
        return out;
    }

    public static List<DonationSite> transformResults(List<SiteResult> results, LocalDate today) {
        List<DonationSite> out = new ArrayList<>();
        if (results == null) {
            return out;
        }
        for (SiteResult result : results) {
            DonationSite transformed = transform(result.site(), result.distanceMiles(), today);
            if (transformed != null) {
                out.add(transformed);
            }
        }
        return out;
    }

    /**
     * The flattened form used inside {@code Donor Context}'s {@code Recent Sites} multi-field. It
     * deliberately omits {@code Operating Days} and {@code Distance Miles} — neither is meaningful
     * for "where this donor last gave", and the inline shape has to match
     * {@link app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.DonorContext#RECENT_SITES_TYPE}.
     */
    public static Map<String, Object> toInlineMap(SiteRecord site) {
        if (site == null) {
            return null;
        }
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Site ID", site.siteId());
        f.put("Name", site.name());
        f.put("Site Type", site.siteType());
        f.put("Address", site.address());
        f.put("City", site.city());
        f.put("State", site.state());
        f.put("ZIP", site.zip());
        f.put("Latitude", site.latitude());
        f.put("Longitude", site.longitude());
        f.put("Open To Public", site.openToPublic());
        f.put("Drive Code", site.driveCode());
        f.put("Sponsor", site.sponsor());
        f.put("Open Time", site.openTime().format(HH_MM));
        f.put("Close Time", site.closeTime().format(HH_MM));
        return f;
    }

    public static List<Map<String, Object>> toInlineMaps(List<SiteRecord> sites) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (sites == null) {
            return out;
        }
        for (SiteRecord site : sites) {
            Map<String, Object> mapped = toInlineMap(site);
            if (mapped != null) {
                out.add(mapped);
            }
        }
        return out;
    }

    private static List<Long> operatingDays(SiteRecord site, LocalDate today) {
        List<Long> days = new ArrayList<>();
        for (LocalDate day : site.operatingDaysBetween(today, SchedulingClock.horizonEnd(today))) {
            days.add(SchedulingClock.toEpochMillis(day));
        }
        return days;
    }
}
