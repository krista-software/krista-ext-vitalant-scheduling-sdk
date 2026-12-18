# Get Donation Sites

## Overview
Finds donation centres and mobile blood drives that are open somewhere in a date range, optionally
near a location. Results come back nearest first when you supply a location, so the first entry is
normally the one to offer.

## Request Details
- **Area**: Sites
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
| Parameter | Type | Required | Description |
|---|---|---|---|
| Date From | Date | Yes | Start of the window the site must be open in. |
| Date To | Date | Yes | End of that window, inclusive. |
| Phlebotomy Type Code | Text | No | Keep only sites offering this type. Omit for any type. |
| ZIP | Text | No | Measure distance from this ZIP's centroid. |
| City | Text | No | Keep only sites in this city, and measure from it when no ZIP or coordinates were given. |
| State | Text | No | Keep only sites in this state. |
| Latitude | Number | No | With Longitude, measure from this exact point. Takes precedence over ZIP and City. |
| Longitude | Number | No | See Latitude. |
| Radius Miles | Number | No | Defaults to **10**. |
| Site Type | PickOne | No | `Fixed`, `Mobile` or `Any`. Defaults to `Any`. |
| Open To Public Only | Switch | No | Defaults to **true**, which hides private workplace drives. |

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Donation Sites | `[ Entity(Donation Site) ]` | Matching sites. Nearest first when a location was given; otherwise ordered by Site ID. |
| Count | Number | How many came back. |
| Result Code | Text | `OK`, `INVALID_INPUT`, `TIMEOUT` or `UNAVAILABLE`. |
| Result Message | Text | Explains the ordering and any fallback that was applied. |

See [Entities](pages/entities.md) for the Donation Site field list.

## Example
**Input**: Date From = today, Date To = today + 20, ZIP = `85251`, Radius Miles = `10`
**Output**: `Result Code` = `OK`, `Count` = `5`, `Result Message` = "5 site(s) within 10 miles,
nearest first.", with `FS-SCOTTSDALE` first at `Distance Miles` = `0`.

## Business Rules
1. **Where distance is measured from**, in order: Latitude + Longitude, then a known ZIP centroid,
   then a known City. The first one that resolves wins.
2. **With no location at all**, every matching site is returned with `Distance Miles` empty, ordered
   by **Site ID**, and the Result Message says so. The radius is not applied — there is nothing to
   measure.
3. **An unknown ZIP falls back to state matching.** Every matching site comes back with
   `Distance Miles` = `25`, and the radius filter is deliberately **not** applied — a 25-mile
   placeholder against a 10-mile radius would otherwise return nothing at all and leave the
   conversation with an empty list it cannot explain. The Result Message says the fallback happened.
4. A site is kept only if it is open on at least one day in the range, after the range is clipped to
   the 21-day horizon.
5. `Open To Public Only` defaults to true, so `MD-ACME-PRIVATE` is hidden unless you explicitly pass
   `false`.
6. `FS-GLENDALE` offers `WB` and `PR` only, so a `PLT` or `PLS` search excludes it.

## Error Handling
- **`INVALID_INPUT`** — Date From is after Date To, or Phlebotomy Type Code is not one of `WB`,
  `PLT`, `PLS`, `PR`.
- **`OK` with an empty list** — nothing matched, or the `no-sites` Scenario Seed is active, or the
  requested dates fall entirely outside the 21-day horizon. The Result Message distinguishes these.
- **`UNAVAILABLE`** — `Mode = sdk`, or the `sdk-down` Scenario Seed.

## Related Requests
- [Get Recent Donation Sites](pages/get-recent-donation-sites.md) — try this first; donors usually
  want the same place as last time.
- [Get Time Slots](pages/get-time-slots.md) — once a site is chosen.
