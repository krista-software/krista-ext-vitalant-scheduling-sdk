package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDateTime;

/**
 * An immutable copy of a {@link SlotRecord} taken while the store's read lock is held, so callers
 * can transform it into an entity after the lock is released without ever observing a half-applied
 * booking.
 */
public record SlotSnapshot(String slotId,
                           String siteId,
                           String phlebotomyTypeCode,
                           LocalDateTime slotStart,
                           LocalDateTime slotEnd,
                           int capacity,
                           int booked,
                           boolean available,
                           String utilisationFlag) {

    static SlotSnapshot of(SlotRecord slot) {
        return new SlotSnapshot(slot.slotId(), slot.siteId(), slot.phlebotomyTypeCode(), slot.slotStart(),
                slot.slotEnd(), slot.capacity(), slot.booked(), slot.available(), slot.utilisationFlag());
    }
}
