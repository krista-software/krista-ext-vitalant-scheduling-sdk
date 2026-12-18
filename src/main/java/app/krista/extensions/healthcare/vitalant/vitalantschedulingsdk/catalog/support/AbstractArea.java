package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.ExtensionResponse.Error.ExceptionType;
import app.krista.extension.executor.Invoker;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.Outcome;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.ResultCode;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared base for every Area.
 *
 * <p>Holds the injected {@link SchedulingService}, {@link TelemetryHelper} and the {@code invokerId},
 * and owns the one {@link #audited} wrapper so each {@code @CatalogRequest} method stays thin:
 * validate, call the service, transform, respond.
 *
 * <p>The wrapper also satisfies the build request's "log every request and its inputs at INFO" — the
 * inputs are logged once, on entry, from the {@link #inputs(Object...)} map each request builds. No
 * connection secret is ever passed through here.
 */
public abstract class AbstractArea {

    /** Telemetry metric prefix for this extension. */
    protected static final String PREFIX = "vitalantscheduling";

    /** Output field carried by every request, alongside its payload. */
    public static final String RESULT_CODE = "Result Code";
    /** Output field carried by every request, alongside its payload. */
    public static final String RESULT_MESSAGE = "Result Message";

    private static final Logger LOG = LoggerFactory.getLogger(AbstractArea.class);

    protected final SchedulingService service;
    protected final TelemetryHelper telemetry;
    protected final String invokerId;

    protected AbstractArea(SchedulingService service, TelemetryHelper telemetry, Invoker invoker) {
        this.service = service;
        this.telemetry = telemetry;
        this.invokerId = invoker.getInvokerId();
    }

    @FunctionalInterface
    protected interface CheckedSupplier<T> {
        T get() throws Exception;
    }

    /** The uniform boundary: INFO logging of the request and its inputs, timing, telemetry, try/catch. */
    protected ExtensionResponse audited(String name, Map<String, Object> inputs,
                                        CheckedSupplier<ExtensionResponse> action) {
        long started = telemetry.start(PREFIX + '.' + name);
        LOG.info("Catalog '{}' started for invoker {} with inputs {}", name, invokerId, inputs);
        try {
            ExtensionResponse response = action.get();
            LOG.info("Catalog '{}' completed in {}ms for invoker {}",
                    name, System.currentTimeMillis() - started, invokerId);
            telemetry.recordSuccess(PREFIX + '.' + name, started);
            return response;
        } catch (IllegalArgumentException e) {
            LOG.warn("Catalog '{}' INPUT: {}", name, e.getMessage());
            telemetry.recordError(PREFIX + '.' + name, started, e);
            return ExtensionResponses.failure(e.getMessage(), ExceptionType.INPUT_ERROR);
        } catch (Exception e) {
            // Transport-level faults map to UNAVAILABLE per the error contract; the stub has none
            // today, but the SDK implementation that replaces it will.
            LOG.error("Catalog '{}' SYSTEM: {}", name, e.getMessage(), e);
            telemetry.recordError(PREFIX + '.' + name, started, e);
            return ExtensionResponses.failure(e.getMessage(), ExceptionType.SYSTEM_ERROR);
        }
    }

    /** A new, insertion-ordered output map. */
    protected static Map<String, Object> out() {
        return new LinkedHashMap<>();
    }

    /** An insertion-ordered map of {@code name, value, name, value, ...} for the entry log. */
    protected static Map<String, Object> inputs(Object... nameValuePairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < nameValuePairs.length; i += 2) {
            map.put(String.valueOf(nameValuePairs[i]), nameValuePairs[i + 1]);
        }
        return map;
    }

    /**
     * Writes {@code Result Code} / {@code Result Message} onto the output map and records the code
     * in telemetry. Every request calls this exactly once.
     */
    protected Map<String, Object> result(Map<String, Object> out, String name, Outcome<?> outcome) {
        out.put(RESULT_CODE, outcome.code());
        out.put(RESULT_MESSAGE, outcome.message());
        if (!ResultCode.OK.equals(outcome.code())) {
            LOG.info("Catalog '{}' returning Result Code {}: {}", name, outcome.code(), outcome.message());
            telemetry.recordResultCode(PREFIX + '.' + name, outcome.code());
        }
        return out;
    }

    /** Count of a list output, as the Number type Krista expects. */
    protected static Double count(java.util.Collection<?> items) {
        return items == null ? 0d : (double) items.size();
    }
}
