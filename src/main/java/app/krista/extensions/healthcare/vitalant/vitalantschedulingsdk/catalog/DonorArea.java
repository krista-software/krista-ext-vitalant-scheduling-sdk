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
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.Validation;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers.DonorContextTransformer;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers.EligibilityTransformer;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.DonorContextResult;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.Outcome;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.EligibilityRecord;

import javax.inject.Inject;
import java.util.Map;

/** Donor area — eligibility (R1) and the consolidated scheduling context (R9). */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
public class DonorArea extends AbstractArea {

    @Inject
    public DonorArea(SchedulingService service, TelemetryHelper telemetry, Invoker invoker) {
        super(service, telemetry, invoker);
    }

    @CatalogRequest(
            id = "localDomainRequest_a3f81c20-6d94-4b57-8e13-9c25f7b0d468",
            name = "Get Eligibility",
            description = "Returns when a donor or prospect becomes eligible to give a given phlebotomy "
                    + "type, together with their last donation and any deferral. Result Code NOT_FOUND "
                    + "when the donor or the type is unknown.",
            area = "Donor",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Eligibility", type = "Entity(Eligibility)", required = false,
            description = "The donor's eligibility for the requested phlebotomy type.")
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getEligibility(
            @Field.Text(name = "Donor Or Prospect ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String donorOrProspectId,
            @Field.Text(name = "Phlebotomy Type Code", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String phlebotomyTypeCode) {
        return audited("GetEligibility",
                inputs("Donor Or Prospect ID", donorOrProspectId, "Phlebotomy Type Code", phlebotomyTypeCode),
                () -> {
                    Validation.requireNonBlank(donorOrProspectId, "Donor Or Prospect ID");
                    Validation.requireNonBlank(phlebotomyTypeCode, "Phlebotomy Type Code");

                    Outcome<EligibilityRecord> outcome =
                            service.getEligibility(donorOrProspectId, phlebotomyTypeCode);
                    Map<String, Object> out = out();
                    out.put("Eligibility", EligibilityTransformer.transform(outcome.value()));
                    result(out, "GetEligibility", outcome);
                    return ExtensionResponses.ok(out);
                });
    }

    @CatalogRequest(
            id = "localDomainRequest_7b40d9e5-1f28-4c63-95a7-8d3e2b6c1049",
            name = "Get Scheduling Context",
            description = "One call that returns a donor's whole scheduling picture: who they are, their "
                    + "last donation and eligibility for that same type, their upcoming appointments, and "
                    + "the sites they have given at recently.",
            area = "Donor",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Donor Context", type = "Entity(Donor Context)", required = false,
            description = "The consolidated donor scheduling context.")
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getSchedulingContext(
            @Field.Text(name = "Donor Or Prospect ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String donorOrProspectId) {
        return audited("GetSchedulingContext",
                inputs("Donor Or Prospect ID", donorOrProspectId),
                () -> {
                    Validation.requireNonBlank(donorOrProspectId, "Donor Or Prospect ID");

                    Outcome<DonorContextResult> outcome = service.getSchedulingContext(donorOrProspectId);
                    Map<String, Object> out = out();
                    out.put("Donor Context", DonorContextTransformer.transform(outcome.value()));
                    result(out, "GetSchedulingContext", outcome);
                    return ExtensionResponses.ok(out);
                });
    }
}
