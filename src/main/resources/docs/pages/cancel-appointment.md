# Cancel Appointment

## Overview
Cancels a booked appointment and releases its slot, so the time becomes available to the next
caller. Returns the appointment with `Status` = `Cancelled`, which the conversation can read back as
confirmation.

## Request Details
- **Area**: Appointments
- **Type**: `CHANGE_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Appointment ID | Text | Yes | From [Get Donor Appointments](pages/get-donor-appointments.md) or the booking response — not the Confirmation ID. |
| Reason | Text | No | Free text, recorded against the cancellation. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Appointment | `Entity(Appointment)` | The cancelled appointment, `Status` = `Cancelled`. Empty when the Result Code is not `OK`. |
| Result Code | Text | `OK`, `NOT_FOUND`, `TIMEOUT` or `UNAVAILABLE`. |
| Result Message | Text | e.g. "Appointment VTL-000001 is cancelled and the slot has been released." |

See [Entities](pages/entities.md) for the Appointment field list.

## Example
**Input**: Appointment ID = `APPT-000001`, Reason = `Donor changed their mind`
**Output**: `Result Code` = `OK`, and the Appointment with `Status` = `Cancelled`. A following
[Get Time Slots](pages/get-time-slots.md) call shows that time open again, and
[Get Donor Appointments](pages/get-donor-appointments.md) no longer lists it.

## Business Rules
1. Cancelling frees exactly one seat in the slot. A slot that was full becomes available again.
2. **Cancelling twice returns `NOT_FOUND`**, not a second cancellation — the appointment is no
   longer in `Booked` status. Treat that as "it was already cancelled", which is usually what the
   caller wanted anyway.
3. The appointment's Request Key is released, so the same key can book again afterwards.
4. Pass the **Appointment ID**, not the Confirmation ID. The Confirmation ID (`VTL-…`) is for
   reading aloud to the donor.

## Error Handling
- **`NOT_FOUND`** — no appointment with that ID, or it is not in `Booked` status any more.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Get Donor Appointments](pages/get-donor-appointments.md) — to find the Appointment ID first.
- [Book Appointment](pages/book-appointment.md) — to rebook at a different time.
