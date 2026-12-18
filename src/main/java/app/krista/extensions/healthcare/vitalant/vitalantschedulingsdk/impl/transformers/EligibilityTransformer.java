package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.Eligibility;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.EligibilityRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SchedulingClock;

import java.util.LinkedHashMap;
import java.util.Map;

/** Stateless {@link EligibilityRecord} to {@link Eligibility} transformer. null-in to null-out. */
public final class EligibilityTransformer {

    private EligibilityTransformer() {
    }

    public static Eligibility transform(EligibilityRecord record) {
        if (record == null) {
            return null;
        }
        Eligibility e = new Eligibility();
        e.donorId = record.donorId();
        e.phlebotomyTypeCode = record.phlebotomyTypeCode();
        e.eligibilityDate = SchedulingClock.toEpochMillis(record.eligibilityDate());
        e.deferralFlag = record.deferralFlag();
        e.lastDonationDate = SchedulingClock.toEpochMillis(record.lastDonationDate());
        e.lastDonationSiteId = record.lastDonationSiteId();
        e.lastDonationTypeCode = record.lastDonationTypeCode();
        return e;
    }

    /**
     * The flattened form used inside {@code Donor Context}'s {@code Last Donation} multi-field —
     * same field names as the entity, as an inline object.
     */
    public static Map<String, Object> toInlineMap(EligibilityRecord record) {
        if (record == null) {
            return null;
        }
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("Donor ID", record.donorId());
        f.put("Phlebotomy Type Code", record.phlebotomyTypeCode());
        f.put("Eligibility Date", SchedulingClock.toEpochMillis(record.eligibilityDate()));
        f.put("Deferral Flag", record.deferralFlag());
        f.put("Last Donation Date", SchedulingClock.toEpochMillis(record.lastDonationDate()));
        f.put("Last Donation Site ID", record.lastDonationSiteId());
        f.put("Last Donation Type Code", record.lastDonationTypeCode());
        return f;
    }
}
