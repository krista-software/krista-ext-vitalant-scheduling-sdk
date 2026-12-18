package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDateTime;

/**
 * An immutable copy of an {@link AppointmentRecord} taken under the store's lock. Returning a
 * snapshot rather than the live record is what makes "the same Request Key returns the SAME
 * Appointment" safe to assert from a caller that may be racing another booking.
 */
public record AppointmentSnapshot(String appointmentId,
                                  String confirmationId,
                                  String donorId,
                                  String siteId,
                                  String siteName,
                                  String slotId,
                                  LocalDateTime slotStart,
                                  String phlebotomyTypeCode,
                                  String status,
                                  String bookingSource,
                                  String requestKey,
                                  long createdAt) {

    static AppointmentSnapshot of(AppointmentRecord record) {
        return new AppointmentSnapshot(record.appointmentId(), record.confirmationId(), record.donorId(),
                record.siteId(), record.siteName(), record.slotId(), record.slotStart(),
                record.phlebotomyTypeCode(), record.status(), record.bookingSource(), record.requestKey(),
                record.createdAt());
    }
}
