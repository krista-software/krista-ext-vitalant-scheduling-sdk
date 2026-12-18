# Release Notes

## Version 1.0.0

First release — the Phase 2 stub. Nine scheduling requests plus the two Setup-area checks, answered
from a deterministic in-memory data set. No outbound network calls.

Built against **Krista Service APIs 1.0.127** (`krista-apis` and `extension-impl-anno-processors`
pinned together), Java 21, Framework 4 (`implementationModel = Krista_4_O`). Deployment target:
Krista 3.7.4 / GC-1.0.59.

### Requests added

- **Test Connection** — confirms the canned data set built cleanly and reports Mode and Scenario
  Seed. Fails when `Mode = sdk`.
- **Health Check** — JVM heap plus the data set's anchor date, horizon end and record counts.
- **Get Eligibility** (R1) — when a donor may next give a phlebotomy type, with their last donation
  and any deferral.
- **Get Donation Sites** (R2) — centres and mobile drives open in a date range, optionally near a
  ZIP, city, state or coordinate pair, nearest first.
- **Get Recent Donation Sites** (R3) — where a donor last gave, most recent first, at most three.
- **Get Time Slots** (R4) — every open 15-minute slot at a site for a type across a date range.
- **Book Appointment** (R5) — books a slot, idempotent on Request Key.
- **Get Donor Appointments** (R6) — a donor's upcoming booked appointments.
- **Cancel Appointment** (R7) — cancels an appointment and releases its slot.
- **Get Donation Site By Code** (R8) — resolves a spoken drive or sponsor code.
- **Get Scheduling Context** (R9) — R3 + R6 + R1 for the donor's last donation type, in one call.

### Entities added

Donation Site, Time Slot, Appointment, Eligibility, Donor Context. See
[Entities](pages/entities.md).

### Behaviour worth knowing

- Every request returns `Result Code` and `Result Message`; conversations branch on the code rather
  than on a thrown error. Only transport failures throw, and they map to `UNAVAILABLE`.
- Booking is idempotent on **Request Key**: a replay returns the same appointment with
  `DUPLICATE_BOOKING` and books nothing further. A different key against a full slot returns
  `SLOT_TAKEN`.
- Bookings and cancellations persist in memory for the life of the connection and are thread-safe —
  two conversations racing for the last seat produce exactly one booking and one `SLOT_TAKEN`.
- A `Get Time Slots` range reaching past the 21-day horizon is clamped silently and the
  `Result Message` says so.
- With no location input, `Get Donation Sites` returns matching sites with no distance, ordered by
  Site ID.
- `Mode = sdk` answers `UNAVAILABLE` on every request until the real SDK is wired in.
- Five Scenario Seeds — `default`, `slot-taken`, `timeout-book`, `sdk-down`, `no-sites` — make the
  error branches reachable on demand. See [Configuration](pages/ExtensionConfiguration.md).
- Every request and its inputs are logged at INFO.

### Known limitations

- **This is a stub.** No Vitalant system is contacted. The data is realistic but invented; see
  [Canned Test Data](pages/canned-data.md).
- **Nothing is authenticated.** The Setup tab collects credentials for all four mechanisms, but no
  token exchange happens — including for `OauthInteractive`. See
  [Authentication](pages/Authentication.md).
- The scheduling horizon is 21 days. Donor `D-1003`'s eligibility date sits deliberately outside it.
