package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk;

import app.krista.extension.executor.Invoker;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.ScenarioSeed;
import org.jvnet.hk2.annotations.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Setup-tab connection configuration.
 *
 * <p>The key constants are the saved-configuration contract — they match the class-level
 * {@code @Field.*} declarations on {@link VitalantSchedulingSdkExtension}. Keep the strings stable.
 *
 * <h2>Two groups of fields</h2>
 * <ul>
 *   <li><b>Stub controls</b> — {@link #MODE} ({@code stub} | {@code sdk}) and {@link #SCENARIO_SEED}.
 *       These are what actually change behaviour today.</li>
 *   <li><b>Credentials</b> — Base URL, Environment and the four authentication mechanisms the
 *       connection may eventually use. All optional, all unused while {@code Mode = stub}: this
 *       build makes no outbound network call, so nothing is ever authenticated. They are collected
 *       now so the Setup tab does not change shape when the real Vitalant Scheduling SDK lands.</li>
 * </ul>
 *
 * <p>Secrets are never logged — {@link #update(Map)} logs only non-sensitive fields.
 */
@Service
public class VitalantSchedulingSdkAttributes {

    private static final Logger LOGGER = LoggerFactory.getLogger(VitalantSchedulingSdkAttributes.class);

    // --- stub controls ---------------------------------------------------------------------------
    public static final String MODE = "Mode";
    public static final String SCENARIO_SEED = "Scenario Seed";

    // --- connection ------------------------------------------------------------------------------
    public static final String BASE_URL = "Base URL";
    public static final String ENVIRONMENT = "Environment";

    // --- credentials (admin picks which set applies via AUTH_TYPE) -------------------------------
    public static final String AUTH_TYPE = "Auth Type";
    public static final String API_KEY = "API Key";
    public static final String CLIENT_ID = "Client Id";
    public static final String CLIENT_SECRET = "Client Secret";
    public static final String AUTHORIZATION_URL = "Authorization URL";
    public static final String TOKEN_URL = "Token URL";
    public static final String USERNAME = "Username";
    public static final String PASSWORD = "Password";

    // --- accepted values -------------------------------------------------------------------------
    public static final String MODE_STUB = "stub";
    public static final String MODE_SDK = "sdk";
    public static final List<String> MODE_VALUES = List.of(MODE_STUB, MODE_SDK);

    public static final String ENVIRONMENT_DEV = "dev";
    public static final String ENVIRONMENT_PROD = "prod";

    public static final String AUTH_API_KEY = "ApiKey";
    public static final String AUTH_OAUTH_CLIENT_CREDENTIALS = "OauthClientCredentials";
    public static final String AUTH_OAUTH_INTERACTIVE = "OauthInteractive";
    public static final String AUTH_BASIC = "BasicAuth";
    public static final List<String> AUTH_TYPE_VALUES =
            List.of(AUTH_API_KEY, AUTH_OAUTH_CLIENT_CREDENTIALS, AUTH_OAUTH_INTERACTIVE, AUTH_BASIC);

    public static final String DEFAULT_SCENARIO_SEED = ScenarioSeed.DEFAULT.value();

    private String mode;
    private String scenarioSeed;
    private String baseUrl;
    private String environment;
    private String authType;
    private String apiKey;
    private String clientId;
    private String clientSecret;
    private String authorizationUrl;
    private String tokenUrl;
    private String username;
    private String password;

    @Inject
    public VitalantSchedulingSdkAttributes(Invoker invoker) {
        this(invoker.getAttributes());
    }

    public VitalantSchedulingSdkAttributes(Map<String, Object> attributes) {
        update(attributes);
    }

    public static VitalantSchedulingSdkAttributes create(Map<String, Object> attributes) {
        return new VitalantSchedulingSdkAttributes(attributes);
    }

    public final void update(Map<String, Object> attributes) {
        this.mode = normalizeMode(getString(attributes, MODE, MODE_STUB));
        this.scenarioSeed = getString(attributes, SCENARIO_SEED, DEFAULT_SCENARIO_SEED);
        this.baseUrl = trimOrNull(getString(attributes, BASE_URL, ""));
        this.environment = getString(attributes, ENVIRONMENT, ENVIRONMENT_DEV);
        this.authType = getString(attributes, AUTH_TYPE, AUTH_API_KEY);
        this.apiKey = getString(attributes, API_KEY, "");
        this.clientId = getString(attributes, CLIENT_ID, "");
        this.clientSecret = getString(attributes, CLIENT_SECRET, "");
        this.authorizationUrl = getString(attributes, AUTHORIZATION_URL, "");
        this.tokenUrl = getString(attributes, TOKEN_URL, "");
        this.username = getString(attributes, USERNAME, "");
        this.password = getString(attributes, PASSWORD, "");
        // Never log a secret. Mode / seed / environment only.
        LOGGER.info("Vitalant Scheduling SDK attributes updated - Mode: {}, Scenario Seed: {}, Environment: {}",
                mode, scenarioSeed, environment);
    }

    /** {@code stub} unless the admin explicitly selected {@code sdk}. */
    public String getMode() {
        return mode;
    }

    public boolean isStubMode() {
        return MODE_STUB.equals(mode);
    }

    public String getScenarioSeed() {
        return scenarioSeed;
    }

    /** The parsed seed, or {@code null} when the configured value is not a recognised seed. */
    public ScenarioSeed resolveScenarioSeed() {
        return ScenarioSeed.fromValue(scenarioSeed);
    }

    /** The seed to actually run with — an unknown value degrades to {@code default} and is logged. */
    public ScenarioSeed effectiveScenarioSeed() {
        ScenarioSeed resolved = resolveScenarioSeed();
        if (resolved == null) {
            LOGGER.warn("Scenario Seed '{}' is not recognised; falling back to '{}'.",
                    scenarioSeed, ScenarioSeed.DEFAULT.value());
            return ScenarioSeed.DEFAULT;
        }
        return resolved;
    }

    public String getBaseUrl() { return baseUrl; }
    public String getEnvironment() { return environment; }
    public String getAuthType() { return authType; }
    public String getApiKey() { return apiKey; }
    public String getClientId() { return clientId; }
    public String getClientSecret() { return clientSecret; }
    public String getAuthorizationUrl() { return authorizationUrl; }
    public String getTokenUrl() { return tokenUrl; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }

    private static String normalizeMode(String raw) {
        String candidate = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        return MODE_SDK.equals(candidate) ? MODE_SDK : MODE_STUB;
    }

    private static String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String getString(Map<String, Object> attributes, String key, String defaultValue) {
        Object value = attributes == null ? null : attributes.get(key);
        return value != null && !value.toString().isBlank() ? value.toString().trim() : defaultValue;
    }
}
