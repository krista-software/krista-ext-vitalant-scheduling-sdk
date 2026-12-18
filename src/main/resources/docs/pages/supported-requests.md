# Supported Requests

Eleven requests across four areas. Nine are the scheduling requests from Solution Design v1.06
§3.1; the other two are the standard Setup-area connectivity checks.

Every request returns **`Result Code`** and **`Result Message`** in addition to the outputs listed
below — see the error contract in [Overview](pages/overview.md).

## Setup

| Request | Type | Output | Page |
|---|---|---|---|
| Test Connection | `QUERY_SYSTEM` | `Success`, `Mode`, `Scenario Seed` | [Test Connection](pages/test-connection.md) |
| Health Check | `QUERY_SYSTEM` | `Is Healthy`, `Heap Used MB`, data-set counts | [Health Check](pages/health-check.md) |

## Donor

| # | Request | Type | Output | Page |
|---|---|---|---|---|
| R1 | Get Eligibility | `QUERY_SYSTEM` | `Entity(Eligibility)` | [Get Eligibility](pages/get-eligibility.md) |
| R9 | Get Scheduling Context | `QUERY_SYSTEM` | `Entity(Donor Context)` | [Get Scheduling Context](pages/get-scheduling-context.md) |

## Sites

| # | Request | Type | Output | Page |
|---|---|---|---|---|
| R2 | Get Donation Sites | `QUERY_SYSTEM` | `[ Entity(Donation Site) ]`, `Count` | [Get Donation Sites](pages/get-donation-sites.md) |
| R3 | Get Recent Donation Sites | `QUERY_SYSTEM` | `[ Entity(Donation Site) ]`, `Count` | [Get Recent Donation Sites](pages/get-recent-donation-sites.md) |
| R8 | Get Donation Site By Code | `QUERY_SYSTEM` | `Entity(Donation Site)` | [Get Donation Site By Code](pages/get-donation-site-by-code.md) |
| R4 | Get Time Slots | `QUERY_SYSTEM` | `[ Entity(Time Slot) ]`, `Count` | [Get Time Slots](pages/get-time-slots.md) |

## Appointments

| # | Request | Type | Output | Page |
|---|---|---|---|---|
| R5 | Book Appointment | `CHANGE_SYSTEM` | `Entity(Appointment)` | [Book Appointment](pages/book-appointment.md) |
| R6 | Get Donor Appointments | `QUERY_SYSTEM` | `[ Entity(Appointment) ]`, `Count` | [Get Donor Appointments](pages/get-donor-appointments.md) |
| R7 | Cancel Appointment | `CHANGE_SYSTEM` | `Entity(Appointment)` | [Cancel Appointment](pages/cancel-appointment.md) |

> **A note on request types.** The build request labelled the read requests `READ_SYSTEM`. Krista's
> `CatalogRequest.Type` enum has exactly three values — `QUERY_SYSTEM`, `CHANGE_SYSTEM` and
> `WAIT_FOR_EVENT` — so the read requests are declared `QUERY_SYSTEM`, which is the framework's name
> for the same thing. Book and Cancel are `CHANGE_SYSTEM` exactly as specified.

## Which Result Codes each request can return

| Request | Codes |
|---|---|
| Get Eligibility | `OK`, `NOT_FOUND`, `TIMEOUT`, `UNAVAILABLE` |
| Get Donation Sites | `OK`, `INVALID_INPUT`, `TIMEOUT`, `UNAVAILABLE` |
| Get Recent Donation Sites | `OK`, `NOT_FOUND`, `UNAVAILABLE` |
| Get Time Slots | `OK`, `NOT_FOUND`, `INVALID_INPUT`, `TIMEOUT`, `UNAVAILABLE` |
| Book Appointment | `OK`, `SLOT_TAKEN`, `DUPLICATE_BOOKING`, `NOT_SCHEDULABLE`, `NOT_FOUND`, `TIMEOUT`, `UNAVAILABLE` |
| Get Donor Appointments | `OK`, `NOT_FOUND`, `UNAVAILABLE` |
| Cancel Appointment | `OK`, `NOT_FOUND`, `UNAVAILABLE`, `TIMEOUT` |
| Get Donation Site By Code | `OK`, `NOT_FOUND`, `UNAVAILABLE` |
| Get Scheduling Context | `OK`, `NOT_FOUND`, `UNAVAILABLE` |

`UNAVAILABLE` can reach any request from the connection itself — `Mode = sdk`, or the `sdk-down`
Scenario Seed. See [Configuration](pages/ExtensionConfiguration.md).

## AI agent (MCP)

No request is exposed as an agent tool (`tool = false` throughout). The consumers are Krista
conversations. Flipping individual requests to `tool = true` is a one-line change per request if
that becomes useful.

## Reference

- [Entities](pages/entities.md) — the five data structures these requests return.
- [Canned Test Data](pages/canned-data.md) — the donor, site and drive IDs to test with.
