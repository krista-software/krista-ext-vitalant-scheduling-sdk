package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support;

import app.krista.ksdk.telemetry.TelemetryMetrics;
import org.jvnet.hk2.annotations.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.HashMap;
import java.util.Map;

/**
 * Telemetry lifecycle wrapper. Recording must NEVER crash business logic (swallow-all), and
 * attributes stay LOW-CARDINALITY — operation name plus status / error class only, never donor ids,
 * names or slot ids.
 */
@Service
public class TelemetryHelper {

    private static final Logger LOG = LoggerFactory.getLogger(TelemetryHelper.class);

    private final TelemetryMetrics metrics;

    @Inject
    public TelemetryHelper(TelemetryMetrics metrics) {
        this.metrics = metrics;
    }

    /** {@code prefix} e.g. {@code vitalantscheduling.BookAppointment}; returns the start timestamp. */
    public long start(String prefix) {
        try {
            metrics.incrementCounter(prefix + ".requests", 1, Map.of());
        } catch (Exception ignored) {
            LOG.trace("telemetry start failed for {}", prefix);
        }
        return System.currentTimeMillis();
    }

    public void recordSuccess(String prefix, long startTime) {
        try {
            long ms = System.currentTimeMillis() - startTime;
            Map<String, String> tags = new HashMap<>();
            tags.put("status", "success");
            metrics.incrementCounter(prefix + ".success", 1, tags);
            metrics.recordDuration(prefix + ".duration", ms, tags);
        } catch (Exception ignored) {
            LOG.trace("telemetry success failed for {}", prefix);
        }
    }

    /** Records a non-OK Result Code. The code itself is low-cardinality, so it is safe as a tag. */
    public void recordResultCode(String prefix, String resultCode) {
        try {
            Map<String, String> tags = new HashMap<>();
            tags.put("result_code", resultCode);
            metrics.incrementCounter(prefix + ".result", 1, tags);
        } catch (Exception ignored) {
            LOG.trace("telemetry result-code failed for {}", prefix);
        }
    }

    public void recordError(String prefix, long startTime, Exception ex) {
        try {
            long ms = System.currentTimeMillis() - startTime;
            Map<String, String> tags = new HashMap<>();
            tags.put("status", "error");
            tags.put("error_class", ex.getClass().getSimpleName());
            metrics.incrementCounter(prefix + ".failure", 1, tags);
            metrics.recordDuration(prefix + ".duration", ms, tags);
        } catch (Exception ignored) {
            LOG.trace("telemetry error failed for {}", prefix);
        }
    }
}
