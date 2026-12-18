# Get Recent Donation Sites

## Overview
Where this donor has given before, most recent first, at most three. Offering the place someone
already knows is usually faster and more welcome than a radius search, so this is normally the first
thing to try.

## Request Details
- **Area**: Sites
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Donor Or Prospect ID | Text | Yes | The donor's ID, e.g. `D-1001`. Matched case-insensitively. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Donation Sites | `[ Entity(Donation Site) ]` | Recent sites, most recent first, at most three. |
| Count | Number | How many came back — `0` to `3`. |
| Result Code | Text | `OK`, `NOT_FOUND` or `UNAVAILABLE`. |
| Result Message | Text | e.g. "1 recent donation site(s), most recent first." |

`Distance Miles` is always empty here — there is no search location involved. See
[Entities](pages/entities.md) for the full field list.

## Example
**Input**: Donor Or Prospect ID = `D-1003`
**Output**: `Result Code` = `OK`, `Count` = `1`, and `MD-GLENDALE-HS` — a *mobile drive*, which runs
on one day only. Check its `Operating Days` before offering it as a destination.

## Business Rules
1. Most recent first, truncated to three.
2. A recent site may be a mobile drive that has already happened or is not running again inside the
   horizon. Confirm with [Get Time Slots](pages/get-time-slots.md) before offering it.
3. An empty list with `Result Code` = `OK` means a known donor with no donation history — different
   from `NOT_FOUND`.

## Error Handling
- **`NOT_FOUND`** — the donor ID is not on file.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Get Donation Sites](pages/get-donation-sites.md) — the wider search, when the recent site does
  not suit.
- [Get Scheduling Context](pages/get-scheduling-context.md) — returns this list alongside
  eligibility and appointments in one call.
