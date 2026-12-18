# Health Check

## Overview
Reports JVM health alongside what the in-memory scheduling data set currently holds — the active
Scenario Seed, the date everything is anchored on, where the horizon ends, and record counts. Use it
when a demo is behaving oddly: a stale anchor date or an unexpected seed explains most surprises.

## Request Details
- **Area**: Setup
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
None.

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Is Healthy | Switch | `true` when the data set is ready. |
| Heap Used MB | Number | JVM heap in use. |
| Scenario Seed | Text | The configured Scenario Seed. |
| Data Anchored On | Date | The "today" the whole data set was generated against. |
| Horizon Ends | Date | The last day with any schedule — anchor plus 20 days. |
| Site Count | Number | Donation sites in the set (10 under `default`). |
| Slot Count | Number | Generated slots across the horizon. |
| Appointment Count | Number | Appointments held, including the pre-seeded one and anything booked this session. |
| Result Code | Text | `OK` or `UNAVAILABLE`. |
| Result Message | Text | What happened, in words. |

## Example
**Input**: none
**Output**: `Is Healthy` = `true`, `Scenario Seed` = `default`, `Data Anchored On` = 2027-01-04,
`Horizon Ends` = 2027-01-24, `Site Count` = `10`, `Appointment Count` = `1`, `Result Code` = `OK`.

## Business Rules
1. `Data Anchored On` should be today. If it is not, the data set is about to re-anchor on the next
   request, which discards in-session bookings — see [Configuration](pages/ExtensionConfiguration.md).
2. `Appointment Count` starts at 1: James Carter's pre-seeded appointment. See
   [Canned Test Data](pages/canned-data.md).

## Error Handling
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed. Heap is still reported; the
  data-set fields are left empty.

## Related Requests
- [Test Connection](pages/test-connection.md)
