package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk;

import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.ChangeLog;
import app.krista.extension.impl.anno.Containerize;
import app.krista.extension.impl.anno.Extension;
import app.krista.extension.impl.anno.Field;
import app.krista.extension.impl.anno.InvokerRequest;
import app.krista.extension.impl.anno.Java;
import app.krista.extension.impl.anno.StaticResource;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingStore;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.Locale;
import java.util.Map;

/**
 * Vitalant Scheduling SDK — extension entry point.
 *
 * <p>A stand-in for Vitalant's appointment-scheduling Java SDK, which does not exist until the end
 * of January 2027. All nine catalog requests are answered from a deterministic in-memory data set
 * generated relative to today; <b>no outbound network call is made while {@code Mode = stub}</b>.
 * When the real SDK lands, the same requests are re-implemented against it and the Phase 2
 * conversations do not change.
 *
 * <h2>Setup tab</h2>
 * Two groups of fields. The <b>stub controls</b> — {@code Mode} and {@code Scenario Seed} — are what
 * actually change behaviour today. The <b>credentials</b> are collected for the future SDK and are
 * all optional and entirely unused in stub mode: {@code Auth Type} selects which of the four
 * mechanisms (API key, OAuth client credentials, interactive OAuth, basic) the connection will use,
 * following the ServiceNow precedent of a {@code @Field.PickOne} selector on the standard Setup tab.
 * Patterns A/B/C keep their credentials there rather than on a custom Authentication tab.
 *
 * <p>Because this build authenticates nothing, no token is ever acquired, stored or logged.
 */
@Field.PickOne(value = VitalantSchedulingSdkAttributes.MODE,
        values = {VitalantSchedulingSdkAttributes.MODE_STUB, VitalantSchedulingSdkAttributes.MODE_SDK},
        required = false,
        description = "'stub' answers from canned data with no network call. 'sdk' is reserved for the "
                + "real Vitalant Scheduling SDK and is not implemented yet.")
@Field.Text(value = VitalantSchedulingSdkAttributes.SCENARIO_SEED, required = false,
        description = "default | slot-taken | timeout-book | sdk-down | no-sites")
@Field.Text(value = VitalantSchedulingSdkAttributes.BASE_URL, required = false,
        description = "Reserved for the real SDK. Unused in stub mode.")
@Field.PickOne(value = VitalantSchedulingSdkAttributes.ENVIRONMENT,
        values = {VitalantSchedulingSdkAttributes.ENVIRONMENT_DEV,
                  VitalantSchedulingSdkAttributes.ENVIRONMENT_PROD},
        required = false,
        description = "Reserved for the real SDK. Unused in stub mode.")
@Field.PickOne(value = VitalantSchedulingSdkAttributes.AUTH_TYPE,
        values = {VitalantSchedulingSdkAttributes.AUTH_API_KEY,
                  VitalantSchedulingSdkAttributes.AUTH_OAUTH_CLIENT_CREDENTIALS,
                  VitalantSchedulingSdkAttributes.AUTH_OAUTH_INTERACTIVE,
                  VitalantSchedulingSdkAttributes.AUTH_BASIC},
        required = false,
        description = "Which credential set below applies. Nothing is authenticated in stub mode.")
@Field.Text(value = VitalantSchedulingSdkAttributes.API_KEY, required = false, isSecured = true,
        description = "Auth Type = ApiKey.")
@Field.Text(value = VitalantSchedulingSdkAttributes.CLIENT_ID, required = false,
        description = "Auth Type = OauthClientCredentials or OauthInteractive.")
@Field.Text(value = VitalantSchedulingSdkAttributes.CLIENT_SECRET, required = false, isSecured = true,
        description = "Auth Type = OauthClientCredentials or OauthInteractive.")
@Field.Text(value = VitalantSchedulingSdkAttributes.AUTHORIZATION_URL, required = false,
        description = "Auth Type = OauthInteractive.")
@Field.Text(value = VitalantSchedulingSdkAttributes.TOKEN_URL, required = false,
        description = "Auth Type = OauthClientCredentials or OauthInteractive.")
@Field.Text(value = VitalantSchedulingSdkAttributes.USERNAME, required = false,
        description = "Auth Type = BasicAuth.")
@Field.Text(value = VitalantSchedulingSdkAttributes.PASSWORD, required = false, isSecured = true,
        description = "Auth Type = BasicAuth.")
@Extension(name = "Vitalant Scheduling SDK", version = "1.0.0",
        description = "Vitalant appointment scheduling for Krista conversations, answered from a "
                + "deterministic canned data set until the real Vitalant Scheduling SDK ships.",
        implementationModel = Extension.ImplementationModel.Krista_4_O)
@Containerize(baseImageVersion = "3.6.2-sp3")
@StaticResource(path = "docs", file = "docs")
@ChangeLog(file = "docs/pages/ReleaseNotes.md")
@Java(version = Java.Version.JAVA_21)
public final class VitalantSchedulingSdkExtension {

    private static final Logger LOGGER = LoggerFactory.getLogger(VitalantSchedulingSdkExtension.class);

    private final Invoker invoker;
    private final VitalantSchedulingSdkAttributes attributes;
    private final SchedulingStore store;
    private final SchedulingService service;

    @Inject
    public VitalantSchedulingSdkExtension(Invoker invoker, VitalantSchedulingSdkAttributes attributes,
                                          SchedulingStore store, SchedulingService service) {
        this.invoker = invoker;
        this.attributes = attributes;
        this.store = store;
        this.service = service;
    }

    /**
     * Setup-tab tabs. Authentication lives on the standard Setup tab for this pattern, so the only
     * custom tab is the Documentation site bundled by {@code @StaticResource}.
     */
    @InvokerRequest(InvokerRequest.Type.CUSTOM_TABS)
    public Map<String, String> customTabs() {
        return Map.of("Documentation", "static/docs");
    }

    /** Validate configuration before it is saved. Throwing rejects the save with the message shown. */
    @InvokerRequest(InvokerRequest.Type.VALIDATE_ATTRIBUTES)
    public void validateAttributes(Map<String, Object> connectionAttributes) {
        VitalantSchedulingSdkAttributes candidate =
                VitalantSchedulingSdkAttributes.create(connectionAttributes);

        Object rawMode = connectionAttributes == null ? null : connectionAttributes.get(
                VitalantSchedulingSdkAttributes.MODE);
        if (rawMode != null && !rawMode.toString().isBlank()
                && !VitalantSchedulingSdkAttributes.MODE_VALUES.contains(
                        rawMode.toString().trim().toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Mode must be 'stub' or 'sdk', but was '" + rawMode + "'.");
        }

        if (candidate.resolveScenarioSeed() == null) {
            throw new IllegalArgumentException("Scenario Seed '" + candidate.getScenarioSeed()
                    + "' is not recognised. Use one of: " + knownSeeds() + ".");
        }

        String authType = candidate.getAuthType();
        if (authType != null && !authType.isBlank()
                && !VitalantSchedulingSdkAttributes.AUTH_TYPE_VALUES.contains(authType)) {
            throw new IllegalArgumentException("Auth Type '" + authType + "' is not recognised. Use one of: "
                    + String.join(", ", VitalantSchedulingSdkAttributes.AUTH_TYPE_VALUES) + ".");
        }

        if (!candidate.isStubMode()) {
            // Allowed, but say plainly what it will do: every request answers UNAVAILABLE.
            LOGGER.warn("Connection saved with Mode = 'sdk'. The Vitalant Scheduling SDK is not implemented "
                    + "yet, so every catalog request will return Result Code UNAVAILABLE until Mode is set "
                    + "back to 'stub'.");
        }
    }

    /**
     * Test-Connection button on the Setup tab. There is nothing to reach over the network, so in stub
     * mode this proves the real thing worth proving: that the canned data set builds cleanly and is
     * anchored on today. A connection left on {@code Mode = sdk} fails here with the reason.
     */
    @InvokerRequest(InvokerRequest.Type.TEST_CONNECTION)
    public void testConnection() {
        var outcome = service.describeConnection();
        if (!outcome.isOk()) {
            LOGGER.error("Test Connection failed for invoker {}: {} - {}",
                    invoker.getInvokerId(), outcome.code(), outcome.message());
            throw new IllegalStateException(outcome.message());
        }
        SchedulingData data = outcome.value();
        LOGGER.info("Test Connection succeeded for invoker {}: seed '{}', anchored {} to {}, {} sites, "
                        + "{} slots.", invoker.getInvokerId(), data.seed().value(), data.anchorDate(),
                data.horizonEnd(), data.inventory().get("sites"), data.inventory().get("slots"));
    }

    /**
     * React to Setup-tab changes. Rebuilding is deliberate: a new Scenario Seed is a different world,
     * and carrying bookings across would make the scenario behave unpredictably.
     */
    @InvokerRequest(InvokerRequest.Type.INVOKER_UPDATED)
    public void attributesUpdated(Map<String, Object> oldAttributes, Map<String, Object> newAttributes) {
        attributes.update(newAttributes);
        store.reset();
        LOGGER.info("Connection updated for invoker {}; in-memory scheduling data was reset.",
                invoker.getInvokerId());
    }

    private static String knownSeeds() {
        StringBuilder sb = new StringBuilder();
        for (ScenarioSeed seed : ScenarioSeed.values()) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(seed.value());
        }
        return sb.toString();
    }
}
