package app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.integration;

import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.AppointmentSnapshot;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.DonorRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.EligibilityRecord;
import app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk.stub.SiteRecord;

import java.util.List;

/**
 * Everything {@code Get Scheduling Context} needs in one shot: who the donor is, their last
 * donation and eligibility for that same type, the appointments they already hold, and the sites
 * they have given at recently.
 */
public record DonorContextResult(DonorRecord donor,
                                 EligibilityRecord lastDonation,
                                 List<AppointmentSnapshot> upcomingAppointments,
                                 List<SiteRecord> recentSites) {
}
