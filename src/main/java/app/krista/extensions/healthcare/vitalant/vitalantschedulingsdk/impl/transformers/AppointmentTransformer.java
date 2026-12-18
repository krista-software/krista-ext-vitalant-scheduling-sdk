package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.Appointment;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Stateless {@link AppointmentSnapshot} to {@link Appointment} transformer. null-in to null-out. */
public final class AppointmentTransformer {

    private AppointmentTransformer() {
    }

    public static Appointment transform(AppointmentSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        Appointment e = new Appointment();
        e.appointmentId = snapshot.appointmentId();
        e.confirmationId = snapshot.confirmationId();
        e.donorId = snapshot.donorId();
        e.siteId = snapshot.siteId();
        e.siteName = snapshot.siteName();
        e.slotStart = SchedulingClock.toEpochMillis(snapshot.slotStart());
        e.phlebotomyTypeCode = snapshot.phlebotomyTypeCode();
        e.status = snapshot.status();
        e.bookingSource = snapshot.bookingSource();
        e.requestKey = snapshot.requestKey();
        e.createdAt = snapshot.createdAt();
        return e;
    }

    public static List<Appointment> transformList(List<AppointmentSnapshot> snapshots) {
        List<Appointment> out = new ArrayList<>();
        if (snapshots == null) {
            return out;
        }
        for (AppointmentSnapshot snapshot : snapshots) {
            Appointment transformed = transform(snapshot);
            if (transformed != null) {
                out.add(transformed);
            }
        }
        return out;
    }

    /**
     * The flattened form used inside {@code Donor Context}'s {@code Upcoming Appointments}
     * multi-field — same field names as the entity, as an inline object.
     */
    public static Map<String, Object> toInlineMap(AppointmentSnapshot snapshot) {
        if (snapshot == null) {
            return null;
        }
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Appointment ID", snapshot.appointmentId());
        f.put("Confirmation ID", snapshot.confirmationId());
        f.put("Donor ID", snapshot.donorId());
        f.put("Site ID", snapshot.siteId());
        f.put("Site Name", snapshot.siteName());
        f.put("Slot Start", SchedulingClock.toEpochMillis(snapshot.slotStart()));
        f.put("Phlebotomy Type Code", snapshot.phlebotomyTypeCode());
        f.put("Status", snapshot.status());
        f.put("Booking Source", snapshot.bookingSource());
        f.put("Request Key", snapshot.requestKey());
        f.put("Created At", snapshot.createdAt());
        return f;
    }

    public static List<Map<String, Object>> toInlineMaps(List<AppointmentSnapshot> snapshots) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (snapshots == null) {
            return out;
        }
        for (AppointmentSnapshot snapshot : snapshots) {
            Map<String, Object> mapped = toInlineMap(snapshot);
            if (mapped != null) {
                out.add(mapped);
            }
        }
        return out;
    }
}
