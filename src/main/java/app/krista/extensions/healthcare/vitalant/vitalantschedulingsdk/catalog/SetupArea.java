package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.CatalogRequest;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Field;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.AbstractArea;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.ExtensionResponses;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.TelemetryHelper;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.Outcome;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingData;

import javax.inject.Inject;
import java.lang.management.ManagementFactory;
import java.util.Map;

/**
 * Setup area — the two standard operator-facing checks.
 *
 * <p>Neither makes a network call. In stub mode "connected" means the canned data set built cleanly
 * and is anchored on today; a connection left on {@code Mode = sdk} reports itself unavailable,
 * because there is nothing to connect to until the real SDK ships.
 */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
public class SetupArea extends AbstractArea {

    @Inject
    public SetupArea(SchedulingService service, TelemetryHelper telemetry, Invoker invoker) {
        super(service, telemetry, invoker);
    }

    @CatalogRequest(
            id = "localDomainRequest_1c9a4e76-2b35-4f08-9d61-7e0c5a3b8f24",
            name = "Test Connection",
            description = "Confirms the Vitalant scheduling stub is configured and its canned data set is "
                    + "ready. Makes no outbound call while Mode is 'stub'.",
            area = "Setup",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Boolean(name = "Success", required = false, attributes = {}, options = {})
    @Field.Text(name = "Mode", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Scenario Seed", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse testConnection() {
        return audited("TestConnection", inputs(), () -> {
            Outcome<SchedulingData> outcome = service.describeConnection();
            Map<String, Object> out = out();
            out.put("Success", outcome.isOk());
            out.put("Mode", service.mode());
            out.put("Scenario Seed", service.configuredScenarioSeed());
            result(out, "TestConnection", outcome);
            return ExtensionResponses.ok(out);
        });
    }

    @CatalogRequest(
            id = "localDomainRequest_5e2b7d13-8c46-4a90-b7f2-1d9e60c4a35b",
            name = "Health Check",
            description = "Reports JVM health plus what the in-memory scheduling data set currently holds: "
                    + "the active Scenario Seed, the date the data is anchored on, and record counts.",
            area = "Setup",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Boolean(name = "Is Healthy", required = false, attributes = {}, options = {})
    @Field(name = "Heap Used MB", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Scenario Seed", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    @Field.Date(name = "Data Anchored On", required = false, includeTimeOfDay = false,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    @Field.Date(name = "Horizon Ends", required = false, includeTimeOfDay = false,
            allowPast = true, allowToday = true, allowFuture = true,
            attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
    @Field(name = "Site Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field(name = "Slot Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field(name = "Appointment Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse healthCheck() {
        return audited("HealthCheck", inputs(), () -> {
            long heapUsedMb = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed() / (1024 * 1024);
            Outcome<SchedulingData> outcome = service.describeConnection();
            Map<String, Object> out = out();
            out.put("Is Healthy", outcome.isOk());
            out.put("Heap Used MB", (double) heapUsedMb);
            out.put("Scenario Seed", service.configuredScenarioSeed());
            if (outcome.isOk()) {
                SchedulingData data = outcome.value();
                Map<String, Integer> inventory = data.inventory();
                out.put("Data Anchored On", SchedulingClock.toEpochMillis(data.anchorDate()));
                out.put("Horizon Ends", SchedulingClock.toEpochMillis(data.horizonEnd()));
                out.put("Site Count", (double) inventory.getOrDefault("sites", 0));
                out.put("Slot Count", (double) inventory.getOrDefault("slots", 0));
                out.put("Appointment Count", (double) inventory.getOrDefault("appointments", 0));
            }
            result(out, "HealthCheck", outcome);
            return ExtensionResponses.ok(out);
        });
    }
}
