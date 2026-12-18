package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extension.executor.Invoker;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.VitalantSchedulingSdkAttributes;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingData;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.StubDataFactory;
import org.jvnet.hk2.annotations.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the one in-memory {@link SchedulingData} per connection.
 *
 * <p>The data set is held in a process-wide map keyed by invoker id rather than in an instance
 * field, so it survives however HK2 chooses to scope this service: a booking made by one catalog
 * request is visible to the next, which is the whole point of "state persists in memory for the
 * connection".
 *
 * <p><b>When the data set is rebuilt</b> (and bookings therefore reset):
 * <ul>
 *   <li>the connection restarts — the map starts empty;</li>
 *   <li>the {@code Scenario Seed} changes — a different seed is a different world;</li>
 *   <li>the calendar day rolls over — the canned data is generated relative to "today", so an
 *       anchor date of yesterday would quietly make "3 days out" wrong. Re-anchoring is what keeps
 *       the build request's "demos never go stale" promise true for a long-lived connection.</li>
 * </ul>
 */
@Service
public class SchedulingStore {

    private static final Logger LOG = LoggerFactory.getLogger(SchedulingStore.class);

    /** invokerId to the live data set. Static so it outlives any per-request HK2 instance. */
    private static final Map<String, SchedulingData> DATA_BY_INVOKER = new ConcurrentHashMap<>();

    private final String invokerId;
    private final VitalantSchedulingSdkAttributes attributes;

    @Inject
    public SchedulingStore(Invoker invoker, VitalantSchedulingSdkAttributes attributes) {
        this.invokerId = invoker.getInvokerId();
        this.attributes = attributes;
    }

    /** The current data set for this connection, building or rebuilding it if needed. */
    public SchedulingData data() {
        return dataFor(invokerId, attributes.effectiveScenarioSeed(), SchedulingClock.today());
    }

    /** Drops this connection's data set; the next call rebuilds it from scratch. */
    public void reset() {
        DATA_BY_INVOKER.remove(invokerId);
        LOG.info("Scheduling data reset for invoker {}", invokerId);
    }

    /**
     * Package-visible seam used by the unit tests to drive the store without an {@link Invoker}.
     * Rebuilds when the seed or the anchor date no longer match what was asked for.
     */
    static SchedulingData dataFor(String key, ScenarioSeed seed, LocalDate today) {
        return DATA_BY_INVOKER.compute(key, (ignored, existing) -> {
            if (existing != null && existing.seed() == seed && existing.anchorDate().equals(today)) {
                return existing;
            }
            if (existing != null) {
                LOG.info("Rebuilding scheduling data for invoker {} (seed {} -> {}, anchor {} -> {}); "
                                + "in-memory bookings are reset.",
                        key, existing.seed().value(), seed.value(), existing.anchorDate(), today);
            } else {
                LOG.info("Building scheduling data for invoker {} with seed '{}' anchored on {}.",
                        key, seed.value(), today);
            }
            return StubDataFactory.build(seed, today);
        });
    }

    /** Test seam — clears every connection's data. */
    static void clearAll() {
        DATA_BY_INVOKER.clear();
    }
}
