# Overview

The Vitalant Scheduling SDK extension connects Krista to Vitalant's donor appointment scheduling.
Use it to tell a donor when they are next eligible to give, find them somewhere to donate, book them
in, and manage the appointment afterwards — all from a Krista conversation or agent.

## Use cases

- **"When can I give again?"** — [Get Eligibility](pages/get-eligibility.md) answers the date and
  whether anything is blocking it.
- **"Where can I give near me?"** — [Get Donation Sites](pages/get-donation-sites.md) searches
  permanent centres and short-lived mobile drives by ZIP, city, state or coordinates.
- **"The same place as last time"** — [Get Recent Donation Sites](pages/get-recent-donation-sites.md)
  offers where the donor last gave before searching more widely.
- **"My work is running a drive, the code is ACME"** —
  [Get Donation Site By Code](pages/get-donation-site-by-code.md) resolves a spoken drive or sponsor
  code and tells you whether it is open to the public.
- **"What times do you have?"** — [Get Time Slots](pages/get-time-slots.md) lists every open
  15-minute slot across a date range.
- **"Book me in"** — [Book Appointment](pages/book-appointment.md), with a Request Key so a retry
  cannot double-book.
- **"What have I got booked?" / "Cancel it"** —
  [Get Donor Appointments](pages/get-donor-appointments.md) and
  [Cancel Appointment](pages/cancel-appointment.md).
- **Everything at once** — [Get Scheduling Context](pages/get-scheduling-context.md) returns the
  donor's whole picture in a single call, which is usually the right way to open a conversation.

## What you can do

The extension exposes **11 requests** across four areas — Setup, Donor, Sites and Appointments. See
[Supported Requests](pages/supported-requests.md) for the full list, or the sidebar for each
request's own page.

## The error contract — read this before writing a conversation

**Every request returns `Result Code` and `Result Message` alongside its payload.** Branch on
`Result Code`; do not rely on catching an error. A "donor not found" or "slot taken" is a normal,
successful response carrying a non-OK code.

| Result Code | Meaning |
|---|---|
| `OK` | The request did what was asked. |
| `NOT_FOUND` | The donor, site, slot or appointment does not exist. |
| `INVALID_INPUT` | The inputs are each present but do not make sense together. |
| `SLOT_TAKEN` | Someone else has the last seat in that slot. |
| `DUPLICATE_BOOKING` | That Request Key already booked; the same appointment is returned. |
| `NOT_SCHEDULABLE` | The donor cannot be scheduled for that slot — deferred, or not yet eligible. |
| `TIMEOUT` | The downstream call did not answer in time. |
| `UNAVAILABLE` | The scheduling back end cannot be reached. |

Only a genuine transport failure throws, and that is reported as `UNAVAILABLE`.

## This build is a stub

There is no Vitalant Scheduling SDK yet — it is expected at the end of January 2027. Until then this
extension answers every request from a deterministic data set generated relative to today, held in
memory for the life of the connection. Bookings and cancellations made during a session are real
within that session; they reset when the connection restarts, when the Scenario Seed changes, or
when the calendar day rolls over and the data re-anchors.

The donors, sites and drives you can use are listed in [Canned Test Data](pages/canned-data.md).
Named [Scenario Seeds](pages/ExtensionConfiguration.md) let you rehearse the error branches on
demand.

## Before you start

1. Create the connection and leave **Mode** on `stub` — see
   [Configuration](pages/ExtensionConfiguration.md).
2. Credentials are optional and unused in this build — see
   [Authentication](pages/Authentication.md).
3. Run **Test Connection** (Setup area) to confirm the data set built cleanly.
