# Get Donor Appointments

## Overview
What a donor currently has booked. Returns only upcoming appointments still in `Booked` status, so
cancelled and past ones never clutter the answer. This is also the request to call after a booking
that timed out, to find out whether it actually went through.

## Request Details
- **Area**: Appointments
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Donor Or Prospect ID | Text | Yes | The donor's ID, e.g. `D-1002`. Matched case-insensitively. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Appointments | `[ Entity(Appointment) ]` | Upcoming booked appointments, earliest first. |
| Count | Number | How many came back. |
| Result Code | Text | `OK`, `NOT_FOUND` or `UNAVAILABLE`. |
| Result Message | Text | e.g. "1 upcoming appointment(s)." |

See [Entities](pages/entities.md) for the Appointment field list.

## Example
**Input**: Donor Or Prospect ID = `D-1002`
**Output**: `Result Code` = `OK`, `Count` = `1`, and one Appointment at `FS-PHOENIX-CENTRAL`, about
9 days out at 10:30, `Phlebotomy Type Code` = `PLT`, `Status` = `Booked`. That is the appointment
the modify/cancel conversation works on.

**Input**: Donor Or Prospect ID = `D-1001`
**Output**: `Result Code` = `OK`, `Count` = `0` — a known donor with nothing booked, which is what
drives the "you've got nothing booked at the moment" greeting.

## Business Rules
1. Only `Status` = `Booked` appointments whose start time is still in the future are returned.
2. Earliest first.
3. An empty list with `OK` means a known donor with nothing booked — distinct from `NOT_FOUND`.
4. Cancelling an appointment removes it from this list immediately.

## Error Handling
- **`NOT_FOUND`** — the donor ID is not on file.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Book Appointment](pages/book-appointment.md), [Cancel Appointment](pages/cancel-appointment.md).
- [Get Scheduling Context](pages/get-scheduling-context.md) — returns this list alongside
  eligibility and recent sites in one call.
