# Book Appointment

## Overview
Books a donor into a specific slot. The distinctive thing about this request is **Request Key**: it
makes booking idempotent, so a conversation that times out and retries cannot double-book the donor.

## Request Details
- **Area**: Appointments
- **Type**: `CHANGE_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Donor Or Prospect ID | Text | Yes | The donor's ID, e.g. `D-1001`. |
| Site ID | Text | Yes | Must be the site the slot belongs to. |
| Slot ID | Text | Yes | Straight from [Get Time Slots](pages/get-time-slots.md). |
| Phlebotomy Type Code | Text | Yes | Must match the slot's own type. |
| Booking Source | Text | No | Defaults to **`Krista Voice`**. |
| Request Key | Text | Yes | Idempotency key. Reuse it to retry safely; change it to book again. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Appointment | `Entity(Appointment)` | The booked appointment — or, on `DUPLICATE_BOOKING`, the existing one. Empty for every other non-OK code. |
| Result Code | Text | `OK`, `SLOT_TAKEN`, `DUPLICATE_BOOKING`, `NOT_SCHEDULABLE`, `NOT_FOUND`, `TIMEOUT` or `UNAVAILABLE`. |
| Result Message | Text | What happened, and what to do about it. |

See [Entities](pages/entities.md) for the Appointment field list.

## Example
**Input**: Donor Or Prospect ID = `D-1001`, Site ID = `FS-SCOTTSDALE`,
Slot ID = `SL-FS-SCOTTSDALE-20270107-0900-WB`, Phlebotomy Type Code = `WB`,
Request Key = `conv-4821-book-1`
**Output**: `Result Code` = `OK`, `Result Message` = "Appointment VTL-000001 is booked.", and an
Appointment with `Status` = `Booked`, `Confirmation ID` = `VTL-000001`, `Booking Source` =
`Krista Voice`.

Repeating that exact call returns `Result Code` = `DUPLICATE_BOOKING` and the **same** Appointment —
same `Appointment ID`, same `Confirmation ID` — and creates nothing new.

## Business Rules — idempotency
1. **The same Request Key returns the same appointment** with `DUPLICATE_BOOKING` and books nothing
   further. Treat it as success: the donor is booked, read them the Confirmation ID.
2. **A different Request Key against a slot with no seat left returns `SLOT_TAKEN`.** Offer another
   time.
3. Use one Request Key per booking *intent* — generate it once when the conversation decides to
   book, and reuse it for every retry of that same decision. Generating a fresh key on retry is what
   causes double bookings.
4. Cancelling an appointment releases its Request Key, so the same key can book again afterwards.

## Business Rules — everything else
5. Slots hold two donors. The first two bookings succeed; the third gets `SLOT_TAKEN`.
6. The Site ID and Phlebotomy Type Code must both match the slot. A mismatch is `NOT_FOUND`, not a
   silent correction.
7. Eligibility is re-checked against the slot's own date. A clinical deferral, or an eligibility
   date after the slot, returns `NOT_SCHEDULABLE` with the reason.
8. Booking is atomic. Two conversations racing for the last seat produce exactly one booking and one
   `SLOT_TAKEN`.

## Error Handling
- **`SLOT_TAKEN`** — no seat left, or the `slot-taken` Scenario Seed is active. Offer the next slot.
- **`DUPLICATE_BOOKING`** — this Request Key already booked; the same appointment is returned.
- **`NOT_SCHEDULABLE`** — clinical deferral, or not yet eligible on that date. The message says
  which. A clinical deferral should go to an agent.
- **`NOT_FOUND`** — unknown donor, site or slot, or the slot does not belong to that site/type.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.
- The **`timeout-book`** Scenario Seed makes this request sleep 9 seconds and then book
  successfully — use it to rehearse "we timed out, let me check" followed by
  [Get Donor Appointments](pages/get-donor-appointments.md), which will show the booking.

## Related Requests
- [Get Time Slots](pages/get-time-slots.md) — where the Slot ID comes from.
- [Get Donor Appointments](pages/get-donor-appointments.md) — confirm afterwards.
- [Cancel Appointment](pages/cancel-appointment.md) — undo.
