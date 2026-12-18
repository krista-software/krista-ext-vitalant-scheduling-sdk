# Get Donation Site By Code

## Overview
Resolves the short code a caller reads out — "my work is running a drive, the code is ACME" — into
the drive itself. The key thing to check on the result is **Open To Public**: a private workplace
drive must not be offered to a general caller.

## Request Details
- **Area**: Sites
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Drive Or Sponsor Code | Text | Yes | The drive code (`GLENHS`, `ASU26`, `ACME`, `TMALL`) or the sponsor name. Matched case-insensitively. |
| Date | Date | No | When given, the drive must actually be running that day. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Donation Site | `Entity(Donation Site)` | The drive. Empty when the Result Code is not `OK`. |
| Result Code | Text | `OK`, `NOT_FOUND` or `UNAVAILABLE`. |
| Result Message | Text | States plainly whether the drive is open to the public. |

See [Entities](pages/entities.md) for the Donation Site field list, and
[Canned Test Data](pages/canned-data.md) for the four codes.

## Example
**Input**: Drive Or Sponsor Code = `ACME`
**Output**: `Result Code` = `OK`, `Result Message` = "Acme Corporation Employee Blood Drive is a
private drive and is not open to the public.", and a Donation Site with `Open To Public` = `false`,
`Drive Code` = `ACME`, `Sponsor` = `Acme Corporation`.

**Input**: Drive Or Sponsor Code = `glenhs`
**Output**: `Result Code` = `OK`, a public drive at Glendale High School offering `WB` and `PR`,
running on one day 8 days out, 09:00–14:00.

## Business Rules
1. Matching is case-insensitive, so a code spelled out over the phone resolves whatever the casing.
2. The sponsor name is accepted as well as the code — "Glendale High School" finds `GLENHS`.
3. **Always check `Open To Public` before offering the drive.** `false` means the drive is for that
   organisation's own people; hand the caller to an agent rather than booking them in.
4. Supplying `Date` turns this into "is this drive running that day?" — a drive that exists but is
   not running on that date answers `NOT_FOUND`.
5. Only mobile drives have codes. Fixed centres are found with
   [Get Donation Sites](pages/get-donation-sites.md).

## Error Handling
- **`NOT_FOUND`** — no such code or sponsor, *or* the drive is not running on the `Date` given. The
  Result Message distinguishes them.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Get Time Slots](pages/get-time-slots.md) — the drive's open times, once it is confirmed public.
