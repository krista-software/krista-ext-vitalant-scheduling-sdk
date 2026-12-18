package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.impl.transformers;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.catalog.entities.DonorContext;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration.DonorContextResult;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.DonorRecord;

/** Stateless {@link DonorContextResult} to {@link DonorContext} transformer. null-in to null-out. */
public final class DonorContextTransformer {

    private DonorContextTransformer() {
    }

    public static DonorContext transform(DonorContextResult result) {
        if (result == null || result.donor() == null) {
            return null;
        }
        DonorRecord donor = result.donor();
        DonorContext e = new DonorContext();
        e.donorId = donor.donorId();
        e.firstName = donor.firstName();
        e.lastName = donor.lastName();
        e.zip = donor.zip();
        e.preferredLanguage = donor.preferredLanguage();
        e.lastDonation = EligibilityTransformer.toInlineMap(result.lastDonation());
        e.upcomingAppointments = AppointmentTransformer.toInlineMaps(result.upcomingAppointments());
        e.recentSites = DonationSiteTransformer.toInlineMaps(result.recentSites());
        return e;
    }
}
