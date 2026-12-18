package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog;

import app.krista.extension.executor.ExtensionResponse;
import app.krista.extension.executor.Invoker;
import app.krista.extension.impl.anno.Attribute;
import app.krista.extension.impl.anno.CatalogRequest;
import app.krista.extension.impl.anno.Domain;
import app.krista.extension.impl.anno.Field;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.Appointment;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.AbstractArea;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.ExtensionResponses;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.TelemetryHelper;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.support.Validation;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers.AppointmentTransformer;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.Outcome;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.SchedulingService;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;

import javax.inject.Inject;
import java.util.List;
import java.util.Map;

/** Appointments area — booking (R5), listing (R6) and cancelling (R7). */
@Domain(id = "catEntryDomain_1a0557f9-3131-4dd9-83ad-1be437350e16",
        name = "Vitalant",
        ecosystemId = "catEntryEcosystem_d8ff8467-5338-44aa-9452-867f225eceb3",
        ecosystemName = "Healthcare",
        ecosystemVersion = "5dd40651-da0a-487c-957a-c9575dfac6d6")
public class AppointmentsArea extends AbstractArea {

    @Inject
    public AppointmentsArea(SchedulingService service, TelemetryHelper telemetry, Invoker invoker) {
        super(service, telemetry, invoker);
    }

    @CatalogRequest(
            id = "localDomainRequest_e18c5f30-6a29-4b74-83d1-5c7f9e0b4268",
            name = "Book Appointment",
            description = "Books a donor into a specific slot. Request Key makes this idempotent: replaying "
                    + "the same key returns the SAME appointment with Result Code DUPLICATE_BOOKING and "
                    + "books nothing further. A different key against a full slot returns SLOT_TAKEN.",
            area = "Appointments",
            type = CatalogRequest.Type.CHANGE_SYSTEM,
            tool = false)
    @Field.Desc(name = "Appointment", type = "Entity(Appointment)", required = false,
            description = "The booked appointment, or the existing one when the Request Key was replayed.")
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse bookAppointment(
            @Field.Text(name = "Donor Or Prospect ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String donorOrProspectId,
            @Field.Text(name = "Site ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String siteId,
            @Field.Text(name = "Slot ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
            String slotId,
            @Field.Text(name = "Phlebotomy Type Code", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
            String phlebotomyTypeCode,
            @Field.Text(name = "Booking Source", required = false,
                    description = "Defaults to 'Krista Voice'.",
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String bookingSource,
            @Field.Text(name = "Request Key", required = true,
                    description = "Idempotency key. Reuse it to retry safely; change it to book again.",
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String requestKey) {
        return audited("BookAppointment",
                inputs("Donor Or Prospect ID", donorOrProspectId, "Site ID", siteId, "Slot ID", slotId,
                        "Phlebotomy Type Code", phlebotomyTypeCode, "Booking Source", bookingSource,
                        "Request Key", requestKey),
                () -> {
                    Validation.requireNonBlank(donorOrProspectId, "Donor Or Prospect ID");
                    Validation.requireNonBlank(siteId, "Site ID");
                    Validation.requireNonBlank(slotId, "Slot ID");
                    Validation.requireNonBlank(phlebotomyTypeCode, "Phlebotomy Type Code");
                    Validation.requireNonBlank(requestKey, "Request Key");

                    Outcome<AppointmentSnapshot> outcome = service.bookAppointment(donorOrProspectId, siteId,
                            slotId, phlebotomyTypeCode, bookingSource, requestKey);
                    Map<String, Object> out = out();
                    out.put("Appointment", AppointmentTransformer.transform(outcome.value()));
                    result(out, "BookAppointment", outcome);
                    return ExtensionResponses.ok(out);
                });
    }

    @CatalogRequest(
            id = "localDomainRequest_6b2e9c48-1d75-4a06-92f3-8e4a7c0d5b19",
            name = "Get Donor Appointments",
            description = "A donor's upcoming appointments that are still in Booked status, earliest first. "
                    + "Cancelled and past appointments are not returned.",
            area = "Appointments",
            type = CatalogRequest.Type.QUERY_SYSTEM,
            tool = false)
    @Field.Desc(name = "Appointments", type = "[ Entity(Appointment) ]", required = false,
            description = "Upcoming booked appointments, earliest first.")
    @Field(name = "Count", type = "Number", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse getDonorAppointments(
            @Field.Text(name = "Donor Or Prospect ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String donorOrProspectId) {
        return audited("GetDonorAppointments",
                inputs("Donor Or Prospect ID", donorOrProspectId),
                () -> {
                    Validation.requireNonBlank(donorOrProspectId, "Donor Or Prospect ID");

                    Outcome<List<AppointmentSnapshot>> outcome =
                            service.getDonorAppointments(donorOrProspectId);
                    List<Appointment> appointments = AppointmentTransformer.transformList(outcome.value());
                    Map<String, Object> out = out();
                    out.put("Appointments", appointments);
                    out.put("Count", count(appointments));
                    result(out, "GetDonorAppointments", outcome);
                    return ExtensionResponses.ok(out);
                });
    }

    @CatalogRequest(
            id = "localDomainRequest_9d03a7f6-5e41-4c28-b065-1f8c3b9e742a",
            name = "Cancel Appointment",
            description = "Cancels a booked appointment and releases its slot, so the time becomes "
                    + "available again. An unknown or already-cancelled appointment returns NOT_FOUND.",
            area = "Appointments",
            type = CatalogRequest.Type.CHANGE_SYSTEM,
            tool = false)
    @Field.Desc(name = "Appointment", type = "Entity(Appointment)", required = false,
            description = "The cancelled appointment, with Status = Cancelled.")
    @Field.Text(name = "Result Code", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "S")}, options = {})
    @Field.Text(name = "Result Message", required = false,
            attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
    public ExtensionResponse cancelAppointment(
            @Field.Text(name = "Appointment ID", required = true,
                    attributes = {@Attribute(name = "visualWidth", value = "M")}, options = {})
            String appointmentId,
            @Field.Text(name = "Reason", required = false,
                    attributes = {@Attribute(name = "visualWidth", value = "L")}, options = {})
            String reason) {
        return audited("CancelAppointment",
                inputs("Appointment ID", appointmentId, "Reason", reason),
                () -> {
                    Validation.requireNonBlank(appointmentId, "Appointment ID");

                    Outcome<AppointmentSnapshot> outcome = service.cancelAppointment(appointmentId, reason);
                    Map<String, Object> out = out();
                    out.put("Appointment", AppointmentTransformer.transform(outcome.value()));
                    result(out, "CancelAppointment", outcome);
                    return ExtensionResponses.ok(out);
                });
    }
}
