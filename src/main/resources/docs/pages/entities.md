# Entities

The five data structures the requests return. Request pages link here instead of repeating the full
field list.

## Donation Site

A place a donor can give — either a permanent Vitalant centre (`Site Type = Fixed`) or a mobile
blood drive (`Site Type = Mobile`) that runs on one day at a school, campus or workplace. Primary
key: **Site ID**.

| Field | Type | Description |
|---|---|---|
| Site ID | Text | Primary key, e.g. `FS-SCOTTSDALE` or `MD-GLENDALE-HS`. |
| Name | Text | Display name, e.g. "Vitalant Scottsdale Donation Center". |
| Site Type | Text | `Fixed` or `Mobile`. |
| Address | Text | Street address. |
| City | Text | City. |
| State | Text | Two-letter state code. |
| ZIP | Text | ZIP code. |
| Latitude | Number | Decimal degrees. |
| Longitude | Number | Decimal degrees. |
| Open To Public | Switch | `false` for a private workplace drive — do not offer it to a caller. |
| Phlebotomy Types Offered | List of Text | Donation type codes, e.g. `WB`, `PLT`, `PLS`, `PR`. |
| Drive Code | Text | Mobile drives only — the short code a caller reads out, e.g. `GLENHS`. Empty for a fixed centre. |
| Sponsor | Text | Mobile drives only — the organisation hosting the drive. Empty for a fixed centre. |
| Operating Days | List of Date | Days within the next 21 on which the site is open. A mobile drive has exactly one. |
| Open Time | Text | `HH:MM`, local to the site. |
| Close Time | Text | `HH:MM`, local to the site. |
| Distance Miles | Number | Straight-line distance from the search location. Populated only by [Get Donation Sites](pages/get-donation-sites.md) when a location was supplied; empty otherwise. |

## Time Slot

One bookable 15-minute appointment slot, for one site and one phlebotomy type. Primary key:
**Slot ID**.

| Field | Type | Description |
|---|---|---|
| Slot ID | Text | Primary key, e.g. `SL-FS-SCOTTSDALE-20270107-0900-WB`. Pass this to [Book Appointment](pages/book-appointment.md). |
| Site ID | Text | References Donation Site.Site ID. |
| Slot Start | Date/Time | When the appointment starts. |
| Slot End | Date/Time | 15 minutes after Slot Start. |
| Phlebotomy Type Code | Text | The donation type this slot is for. |
| Capacity | Number | How many donors the slot holds (2 throughout the canned data). |
| Booked | Number | How many of those seats are taken. |
| Available | Switch | `true` while `Booked < Capacity`. [Get Time Slots](pages/get-time-slots.md) returns only available slots. |
| Utilisation Flag | Text | `Low`, `Normal` or `High`. `High` means the site is busy around then — worth offering an alternative. |

## Appointment

A donation appointment held by a donor. Primary key: **Appointment ID**.

| Field | Type | Description |
|---|---|---|
| Appointment ID | Text | Primary key. Pass this to [Cancel Appointment](pages/cancel-appointment.md). |
| Confirmation ID | Text | The short reference to read back to the donor, e.g. `VTL-000001`. |
| Donor ID | Text | Who the appointment is for. |
| Site ID | Text | References Donation Site.Site ID. |
| Site Name | Text | Copied in so the conversation does not need a second lookup. |
| Slot Start | Date/Time | When the appointment starts. |
| Phlebotomy Type Code | Text | The donation type booked. |
| Status | Text | `Booked`, `Cancelled` or `Completed`. |
| Booking Source | Text | Where the booking came from. Defaults to `Krista Voice`. |
| Request Key | Text | The idempotency key the booking was made with. |
| Created At | Date/Time | When the booking was made. |

## Eligibility

Whether, and from when, a donor may give a particular phlebotomy type. Primary key: **Donor ID**.

| Field | Type | Description |
|---|---|---|
| Donor ID | Text | Primary key. |
| Phlebotomy Type Code | Text | The type this answer is about. |
| Eligibility Date | Date | Last Donation Date plus the type's interval — `WB` +56 days, `PLT` +7, `PLS` +28, `PR` +112. |
| Deferral Flag | Text | `None` (eligible now), `DateBased` (eligible from Eligibility Date), or `Clinical` (medically deferred — hand to an agent). |
| Last Donation Date | Date | When the donor last gave. |
| Last Donation Site ID | Text | Where they last gave. |
| Last Donation Type Code | Text | What they last gave. |

## Donor Context

A donor's whole scheduling picture in one object, returned by
[Get Scheduling Context](pages/get-scheduling-context.md). Primary key: **Donor ID**.

| Field | Type | Description |
|---|---|---|
| Donor ID | Text | Primary key. |
| First Name | Text | Given name. |
| Last Name | Text | Family name. |
| ZIP | Text | The donor's own ZIP — a sensible default for a nearby-site search. |
| Preferred Language | Text | `en` or `es`. |
| Last Donation | Object | The Eligibility fields for the donor's own last donation type. |
| Upcoming Appointments | List of objects | The Appointment fields, for appointments still in `Booked` status, earliest first. |
| Recent Sites | List of objects | The Donation Site fields, most recent first, at most three. Omits `Operating Days` and `Distance Miles`, which are not meaningful for "where this donor last gave". |

> **Why those three are objects rather than nested entities.** A Krista `@Entity` may never declare
> a field typed `Entity(X)` or `[ Entity(X) ]` — one entity cannot structurally nest another. They
> therefore use the multi-field inline-object form, which keeps every field name identical to the
> corresponding entity above. The data is exactly what
> [Get Eligibility](pages/get-eligibility.md),
> [Get Donor Appointments](pages/get-donor-appointments.md) and
> [Get Recent Donation Sites](pages/get-recent-donation-sites.md) return individually.

## Phlebotomy type codes

| Code | Donation type | Deferral interval |
|---|---|---|
| `WB` | Whole Blood | 56 days |
| `PLT` | Platelets | 7 days |
| `PLS` | Plasma | 28 days |
| `PR` | Power Red | 112 days |
