# Get Eligibility

## Overview
Answers "when can I give again?" for one donor and one donation type. Returns the eligibility date,
what is blocking it if anything, and the donor's last donation. This is the request that separates
"book me in now" from "not yet" from "talk to a person".

## Request Details
- **Area**: Donor
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Donor Or Prospect ID | Text | Yes | The donor's ID, e.g. `D-1001`. Matched case-insensitively. |
| Phlebotomy Type Code | Text | Yes | `WB`, `PLT`, `PLS` or `PR`. Matched case-insensitively. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Eligibility | `Entity(Eligibility)` | The eligibility answer. Empty when the Result Code is not `OK`. |
| Result Code | Text | `OK`, `NOT_FOUND`, `TIMEOUT` or `UNAVAILABLE`. |
| Result Message | Text | A sentence you can say out loud, e.g. "Eligible from 2027-01-06." |

See [Entities](pages/entities.md) for the Eligibility field list.

## Example
**Input**: Donor Or Prospect ID = `D-1002`, Phlebotomy Type Code = `PLT`
**Output**: `Result Code` = `OK`, `Result Message` = "Eligible from 2027-01-06.", and an Eligibility
with `Eligibility Date` two days out, `Deferral Flag` = `DateBased`, `Last Donation Date` five days
ago, `Last Donation Site ID` = `FS-PHOENIX-CENTRAL`.

## Business Rules
1. **The interval belongs to the type you ask about, not the type last given.** Eligibility Date =
   Last Donation Date + `WB` 56 / `PLT` 7 / `PLS` 28 / `PR` 112 days. Asking about `WB` for someone
   whose last donation was plasma still measures 56 days from that plasma donation.
2. `Deferral Flag` = `Clinical` overrides everything — that donor cannot be scheduled for any type,
   however much time passes. Hand the call to an agent.
3. `Deferral Flag` = `DateBased` while Eligibility Date is in the future, `None` once it has passed.

## Error Handling
- **`NOT_FOUND`** — the donor ID is not on file, *or* the phlebotomy type code is not one of the
  four. The `Result Message` distinguishes them and lists the known codes.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Get Scheduling Context](pages/get-scheduling-context.md) — includes this answer for the donor's
  own last donation type, plus their appointments and recent sites, in one call.
- [Book Appointment](pages/book-appointment.md) — re-checks eligibility and returns
  `NOT_SCHEDULABLE` if the donor is not yet clear for that slot's date.
