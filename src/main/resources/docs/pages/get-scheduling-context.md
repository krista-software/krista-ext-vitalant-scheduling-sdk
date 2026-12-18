# Get Scheduling Context

## Overview
One call that returns a donor's whole scheduling picture: who they are, their last donation and
eligibility for that same type, the appointments they already hold, and the sites they have given at
recently. This is usually the right way to open a scheduling conversation — it replaces three
separate round trips with one.

## Request Details
- **Area**: Donor
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Donor Or Prospect ID | Text | Yes | The donor's ID, e.g. `D-1001`. Matched case-insensitively. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Donor Context | `Entity(Donor Context)` | The consolidated picture. Empty when the Result Code is not `OK`. |
| Result Code | Text | `OK`, `NOT_FOUND` or `UNAVAILABLE`. |
| Result Message | Text | A one-line summary, e.g. "Maria Lopez: 0 upcoming appointment(s), 1 recent site(s)." |

Donor Context carries `Last Donation`, `Upcoming Appointments` and `Recent Sites` as inline objects
rather than nested entities — the field names are identical to the Eligibility, Appointment and
Donation Site entities. See [Entities](pages/entities.md) for why and for the full field lists.

## Example
**Input**: Donor Or Prospect ID = `D-1001`
**Output**: `Result Code` = `OK`; a Donor Context for Maria Lopez, ZIP `85251`, Preferred Language
`es`; `Last Donation` showing `WB` 70 days ago at `FS-SCOTTSDALE` with `Deferral Flag` = `None`;
`Upcoming Appointments` empty; `Recent Sites` containing just `FS-SCOTTSDALE`.

That shape is what drives the "you've got nothing booked — shall I look at Scottsdale again?"
opening.

## Business Rules
1. The eligibility block is for the donor's **own last donation type**, not a fixed type. For
   `D-1002`, whose last donation was platelets, `Last Donation.Phlebotomy Type Code` is `PLT`.
2. `Upcoming Appointments` contains only appointments still in `Booked` status whose start time is
   in the future — the same set [Get Donor Appointments](pages/get-donor-appointments.md) returns.
3. `Recent Sites` is most recent first and never longer than three — the same list
   [Get Recent Donation Sites](pages/get-recent-donation-sites.md) returns.

## Error Handling
- **`NOT_FOUND`** — the donor ID is not on file.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Get Eligibility](pages/get-eligibility.md), [Get Donor Appointments](pages/get-donor-appointments.md),
  [Get Recent Donation Sites](pages/get-recent-donation-sites.md) — the three requests this one
  consolidates.
