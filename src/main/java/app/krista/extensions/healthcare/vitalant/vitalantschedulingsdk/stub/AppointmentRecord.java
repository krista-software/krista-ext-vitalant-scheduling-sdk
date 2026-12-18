package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDateTime;

/**
 * A booked, cancelled or completed appointment.
 *
 * <p>{@code status} is the only mutable field; it is written only while holding
 * {@link SchedulingData}'s write lock.
 */
public final class AppointmentRecord {

    public static final String STATUS_BOOKED = "Booked";
    public static final String STATUS_CANCELLED = "Cancelled";
    public static final String STATUS_COMPLETED = "Completed";

    private final String appointmentId;
    private final String confirmationId;
    private final String donorId;
    private final String siteId;
    private final String siteName;
    private final String slotId;
    private final LocalDateTime slotStart;
    private final String phlebotomyTypeCode;
    private final String bookingSource;
    private final String requestKey;
    private final long createdAt;

    private String status;
    private String cancellationReason;

    public AppointmentRecord(String appointmentId, String confirmationId, String donorId, String siteId,
                             String siteName, String slotId, LocalDateTime slotStart, String phlebotomyTypeCode,
                             String status, String bookingSource, String requestKey, long createdAt) {
        this.appointmentId = appointmentId;
        this.confirmationId = confirmationId;
        this.donorId = donorId;
        this.siteId = siteId;
        this.siteName = siteName;
        this.slotId = slotId;
        this.slotStart = slotStart;
        this.phlebotomyTypeCode = phlebotomyTypeCode;
        this.status = status;
        this.bookingSource = bookingSource;
        this.requestKey = requestKey;
        this.createdAt = createdAt;
    }

    public String appointmentId() { return appointmentId; }
    public String confirmationId() { return confirmationId; }
    public String donorId() { return donorId; }
    public String siteId() { return siteId; }
    public String siteName() { return siteName; }
    public String slotId() { return slotId; }
    public LocalDateTime slotStart() { return slotStart; }
    public String phlebotomyTypeCode() { return phlebotomyTypeCode; }
    public String status() { return status; }
    public String bookingSource() { return bookingSource; }
    public String requestKey() { return requestKey; }
    public long createdAt() { return createdAt; }
    public String cancellationReason() { return cancellationReason; }

    public boolean isBooked() {
        return STATUS_BOOKED.equals(status);
    }

    /** Call only while holding the store's write lock. */
    void cancel(String reason) {
        this.status = STATUS_CANCELLED;
        this.cancellationReason = reason;
    }
}
