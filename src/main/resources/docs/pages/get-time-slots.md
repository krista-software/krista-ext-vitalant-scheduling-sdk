# Get Time Slots

## Overview
Every open 15-minute appointment slot at one site, for one donation type, across a date range. Full
slots are not returned, so whatever comes back can be offered as-is. The first entry is the earliest
available time.

## Request Details
- **Area**: Sites
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Site ID | Text | Yes | e.g. `FS-SCOTTSDALE`. Matched case-insensitively. |
| Date From | Date | Yes | First day to look at. |
| Date To | Date | Yes | Last day to look at, inclusive. |
| Phlebotomy Type Code | Text | Yes | `WB`, `PLT`, `PLS` or `PR`. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Time Slots | `[ Entity(Time Slot) ]` | Open slots, earliest first. Only slots with `Available` = `true`. |
| Count | Number | How many came back. |
| Result Code | Text | `OK`, `NOT_FOUND`, `INVALID_INPUT`, `TIMEOUT` or `UNAVAILABLE`. |
| Result Message | Text | Says how many, over what range, and whether the range was clamped. |

See [Entities](pages/entities.md) for the Time Slot field list.

## Example
**Input**: Site ID = `FS-SCOTTSDALE`, Date From = today, Date To = today + 20,
Phlebotomy Type Code = `WB`
**Output**: `Result Code` = `OK`; the first Time Slot is **3 days out at 09:00** — everything
earlier is fully booked in the canned data. `Utilisation Flag` = `Low`, `Capacity` = `2`,
`Booked` = `0`.

## Business Rules
1. **The whole range is covered**, not just the first day with availability.
2. Only `Available = true` slots are returned. A slot whose `Booked` has reached `Capacity`
   disappears, and reappears if the appointment is cancelled.
3. **A range reaching past the 21-day horizon is clamped silently** and still returns `OK`. The
   Result Message says the clamp happened and gives the real horizon dates.
4. A range entirely outside the horizon returns `OK` with an empty list, not an error.
5. **Closed days simply have no slots** — every fixed centre on a Sunday, and `FS-MESA` on a
   Wednesday as well. That is a normal `OK` with an empty list, so check the site's `Operating Days`
   if you need to explain *why* to the caller.
6. Asking for a type the site does not offer returns `OK` with an empty list and a Result Message
   naming what the site does offer — `FS-GLENDALE` with `PLT`, for instance.
7. `Utilisation Flag` = `High` is a steer, not a block: those slots are bookable, but the site is
   busy around then. `FS-TEMPE` reads `High` between 15:00 and 17:00 every day.

## Error Handling
- **`NOT_FOUND`** — no site with that Site ID.
- **`INVALID_INPUT`** — Date From is after Date To, or the phlebotomy type code is not one of the
  four.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Best Practices
- Pass the `Slot ID` straight through to [Book Appointment](pages/book-appointment.md); do not
  reconstruct it from the date and time.
- When the caller's preferred time is missing, the returned slots are already the answer to "what
  about the morning, midday or the afternoon?" — group them by hour rather than making a second
  call.

## Related Requests
- [Get Donation Sites](pages/get-donation-sites.md) — to choose a site first.
- [Book Appointment](pages/book-appointment.md) — to take one of these slots.
