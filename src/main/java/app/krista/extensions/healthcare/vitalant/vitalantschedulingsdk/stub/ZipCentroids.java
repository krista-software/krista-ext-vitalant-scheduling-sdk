package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Straight-line distance between ZIP centroids, for the {@code Distance Miles} field on
 * {@code Get Donation Sites}.
 *
 * <p>The table covers the ZIPs used by the canned data set. The coordinates are approximate
 * centroids — good enough to order sites sensibly for a demo, and explicitly NOT a geocoding
 * service. An unknown ZIP falls back to the fixed {@link #FALLBACK_DISTANCE_MILES} distance (see
 * {@code SchedulingService} for how that fallback also bypasses the radius filter, since an
 * approximation that large would otherwise exclude every site).
 */
public final class ZipCentroids {

    /** Distance reported for every site when the caller's ZIP is not in the table. */
    public static final double FALLBACK_DISTANCE_MILES = 25d;

    private static final double EARTH_RADIUS_MILES = 3958.7613d;

    private static final Map<String, double[]> CENTROIDS = new LinkedHashMap<>();
    private static final Map<String, String> CITY_TO_ZIP = new LinkedHashMap<>();

    static {
        put("85251", 33.4942d, -111.9261d, "Scottsdale");
        put("85004", 33.4537d, -112.0712d, "Phoenix");
        put("85281", 33.4255d, -111.9400d, "Tempe");
        put("85301", 33.5387d, -112.1860d, "Glendale");
        put("85711", 32.2130d, -110.8800d, "Tucson");
        put("85201", 33.4350d, -111.8400d, "Mesa");
    }

    private ZipCentroids() {
    }

    private static void put(String zip, double lat, double lon, String city) {
        CENTROIDS.put(zip, new double[] {lat, lon});
        CITY_TO_ZIP.put(city.toLowerCase(Locale.ROOT), zip);
    }

    /** {@code {lat, lon}} for a known ZIP, or {@code null}. */
    public static double[] forZip(String zip) {
        if (zip == null || zip.isBlank()) {
            return null;
        }
        double[] found = CENTROIDS.get(zip.trim());
        return found == null ? null : new double[] {found[0], found[1]};
    }

    /** {@code {lat, lon}} for a known city name (case-insensitive), or {@code null}. */
    public static double[] forCity(String city) {
        if (city == null || city.isBlank()) {
            return null;
        }
        String zip = CITY_TO_ZIP.get(city.trim().toLowerCase(Locale.ROOT));
        return zip == null ? null : forZip(zip);
    }

    public static boolean knowsZip(String zip) {
        return forZip(zip) != null;
    }

    /** Great-circle distance in statute miles, rounded to one decimal place. */
    public static double milesBetween(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(EARTH_RADIUS_MILES * c * 10d) / 10d;
    }
}
