package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;

/**
 * A donation site as one search returned it — the site itself plus the {@code Distance Miles} for
 * this particular query. Distance is {@code null} when the caller gave nothing to measure from.
 */
public record SiteResult(SiteRecord site, Double distanceMiles) {

    public static SiteResult of(SiteRecord site) {
        return new SiteResult(site, null);
    }
}
