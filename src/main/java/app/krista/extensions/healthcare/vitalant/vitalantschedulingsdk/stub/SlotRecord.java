package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * One bookable 15-minute appointment slot for a given site and phlebotomy type.
 *
 * <p>The {@code booked} counter is the only mutable state in the data set. Every read and write goes
 * through {@link SchedulingData}'s read/write lock, so this class deliberately has no synchronisation
 * of its own — holding one lock for the whole store keeps "book the last seat" atomic across the
 * capacity check and the increment.
 */
public final class SlotRecord {

    public static final String UTILISATION_LOW = "Low";
    public static final String UTILISATION_NORMAL = "Normal";
    public static final String UTILISATION_HIGH = "High";

    private final String slotId;
    private final String siteId;
    private final String phlebotomyTypeCode;
    private final LocalDateTime slotStart;
    private final LocalDateTime slotEnd;
    private final int capacity;
    private final boolean forcedHighUtilisation;

    private int booked;

    public SlotRecord(String slotId, String siteId, String phlebotomyTypeCode, LocalDateTime slotStart,
                      LocalDateTime slotEnd, int capacity, int booked, boolean forcedHighUtilisation) {
        this.slotId = slotId;
        this.siteId = siteId;
        this.phlebotomyTypeCode = phlebotomyTypeCode;
        this.slotStart = slotStart;
        this.slotEnd = slotEnd;
        this.capacity = capacity;
        this.booked = booked;
        this.forcedHighUtilisation = forcedHighUtilisation;
    }

    public String slotId() { return slotId; }
    public String siteId() { return siteId; }
    public String phlebotomyTypeCode() { return phlebotomyTypeCode; }
    public LocalDateTime slotStart() { return slotStart; }
    public LocalDateTime slotEnd() { return slotEnd; }
    public LocalDate date() { return slotStart.toLocalDate(); }
    public int capacity() { return capacity; }
    public int booked() { return booked; }

    public boolean available() {
        return booked < capacity;
    }

    /** Call only while holding the store's write lock. */
    void incrementBooked() {
        booked++;
    }

    /** Call only while holding the store's write lock. */
    void decrementBooked() {
        if (booked > 0) {
            booked--;
        }
    }

    /**
     * {@code High} when the slot is explicitly flagged busy by the canned data (the FS-TEMPE
     * 15:00-17:00 window) or is full, {@code Normal} when partly taken, {@code Low} when empty.
     */
    public String utilisationFlag() {
        if (forcedHighUtilisation || booked >= capacity) {
            return UTILISATION_HIGH;
        }
        return booked > 0 ? UTILISATION_NORMAL : UTILISATION_LOW;
    }
}
