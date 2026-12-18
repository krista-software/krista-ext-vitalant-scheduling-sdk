package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.TimeSlot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SlotSnapshot;

import java.util.ArrayList;
import java.util.List;

/** Stateless {@link SlotSnapshot} to {@link TimeSlot} transformer. null-in to null-out. */
public final class TimeSlotTransformer {

    private TimeSlotTransformer() {
    }

    public static TimeSlot transform(SlotSnapshot slot) {
        if (slot == null) {
            return null;
        }
        TimeSlot e = new TimeSlot();
        e.slotId = slot.slotId();
        e.siteId = slot.siteId();
        e.slotStart = SchedulingClock.toEpochMillis(slot.slotStart());
        e.slotEnd = SchedulingClock.toEpochMillis(slot.slotEnd());
        e.phlebotomyTypeCode = slot.phlebotomyTypeCode();
        e.capacity = (double) slot.capacity();
        e.booked = (double) slot.booked();
        e.available = slot.available();
        e.utilisationFlag = slot.utilisationFlag();
        return e;
    }

    public static List<TimeSlot> transformList(List<SlotSnapshot> slots) {
        List<TimeSlot> out = new ArrayList<>();
        if (slots == null) {
            return out;
        }
        for (SlotSnapshot slot : slots) {
            TimeSlot transformed = transform(slot);
            if (transformed != null) {
                out.add(transformed);
            }
        }
        return out;
    }
}
