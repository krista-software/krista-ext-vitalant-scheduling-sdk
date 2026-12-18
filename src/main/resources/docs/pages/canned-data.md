# Canned Test Data

Everything the stub knows about, with `Scenario Seed = default`. These are the IDs to read aloud to
Val when testing. All dates are **relative to today**, so the set never goes stale.

## Donors

Any ID other than these five returns `NOT_FOUND`.

| Donor ID | Name | ZIP | Language | Last donation | Eligible | Appointments | The path it exercises |
|---|---|---|---|---|---|---|---|
| `D-1001` | Maria Lopez | 85251 | `es` | `WB`, 70 days ago, `FS-SCOTTSDALE` | now | none | "No appointment booked" greeting, then offer last site |
| `D-1002` | James Carter | 85004 | `en` | `PLT`, 5 days ago, `FS-PHOENIX-CENTRAL` | in 2 days | one, ~9 days out, `FS-PHOENIX-CENTRAL` 10:30 `PLT` | Modify / cancel |
| `D-1003` | Ana Ruiz | 85301 | `en` | `WB`, 20 days ago, `MD-GLENDALE-HS` (a mobile drive) | in 36 days — past the 21-day horizon | none | "Not yet eligible" |
| `D-1004` | Robert King | 85711 | `en` | `WB`, 60 days ago, `FS-TUCSON` | never — `Deferral Flag = Clinical` | none | Clinical deferral, hand to an agent |
| `D-1005` | Lin Chen | 85281 | `en` | `PLS`, 40 days ago, `FS-TEMPE` | now | none | Nearest site, and the AM / midday / PM choice |

> **Eligibility is per type.** The interval applies to the requested type, not the type last given.
> So `D-1005`, who last gave plasma 40 days ago, is eligible for `PLS` now (+28 days) but not for
> `WB` for another 16 days (+56). `D-1001` is the one canned donor who can book whole blood inside
> the 21-day horizon.

## Fixed donation centres

All open to the public, Monday to Saturday 07:00–19:00, **closed Sundays**.

| Site ID | Name | City | ZIP | Types | Note |
|---|---|---|---|---|---|
| `FS-SCOTTSDALE` | Vitalant Scottsdale Donation Center | Scottsdale | 85251 | all four | First free `WB` slot is **3 days out at 09:00**; everything before is fully booked |
| `FS-PHOENIX-CENTRAL` | Vitalant Phoenix Central Donation Center | Phoenix | 85004 | all four | James Carter's 10:30 `PLT` slot ~9 days out reads `Booked = 2` |
| `FS-TEMPE` | Vitalant Tempe Donation Center | Tempe | 85281 | all four | **Tomorrow 10:00–12:00 is fully booked**; 15:00–17:00 always reads `High` utilisation |
| `FS-GLENDALE` | Vitalant Glendale Donation Center | Glendale | 85301 | `WB`, `PR` only | |
| `FS-TUCSON` | Vitalant Tucson Donation Center | Tucson | 85711 | all four | |
| `FS-MESA` | Vitalant Mesa Donation Center | Mesa | 85201 | all four | **Also closed Wednesdays** — the "is the site open that date?" branch |

## Mobile blood drives

Each runs on exactly one day. Look them up by code with
[Get Donation Site By Code](pages/get-donation-site-by-code.md).

| Site ID | Code | Sponsor | ZIP | Day | Hours | Types | Public? |
|---|---|---|---|---|---|---|---|
| `MD-ASU-TEMPE` | `ASU26` | Arizona State University | 85281 | 3 days out | 10:00–16:00 | `WB` | Yes |
| `MD-ACME-PRIVATE` | `ACME` | Acme Corporation | 85004 | 5 days out | 09:00–15:00 | `WB` | **No** — the "private drive, hand to an agent" branch |
| `MD-GLENDALE-HS` | `GLENHS` | Glendale High School | 85301 | 8 days out | 09:00–14:00 | `WB`, `PR` | Yes |
| `MD-TUCSON-MALL` | `TMALL` | Tucson Mall | 85711 | 12 days out | 11:00–17:00 | `WB`, `PR` | Yes |

Codes match case-insensitively, and the sponsor name works too.

## Slots

Every operating day, 15-minute starts, capacity 2 per slot. Fixed centres run 07:00 to 18:45 (48
slots per day per type); mobile drives run between their own open and close times. Slot IDs look
like `SL-<SITE>-<yyyyMMdd>-<HHmm>-<TYPE>`, for example
`SL-FS-SCOTTSDALE-20270107-0900-WB`.

## Values this stub had to choose

The build request did not specify these, so they were picked here and are recorded for the record:

- **Hours for three of the four mobile drives.** Only `MD-GLENDALE-HS` had stated hours. The other
  three were spread across morning, midday and afternoon so the AM / midday / PM branch works at a
  drive as well as at `FS-TEMPE`.
- **`MD-ACME-PRIVATE`'s phlebotomy types** — set to `WB`. The private-drive branch keys off
  `Open To Public`, not the type list.
- **Street addresses** are plausible placeholders, not Vitalant's real ones.
- **ZIP centroids** are approximate, good enough to order sites sensibly for a demo. An unknown ZIP
  falls back to a flat 25 miles — see [Get Donation Sites](pages/get-donation-sites.md).
- **A dated exception that lands on a closed day** resolves forward to the next day the site is
  open. "3 days out" at `FS-SCOTTSDALE` and "9 days out" for James Carter therefore never vanish
  because the arithmetic hit a Sunday.

## When the data resets

The data set is rebuilt — and in-session bookings discarded — when the connection restarts, when the
**Scenario Seed** changes, or when the calendar day rolls over and the set re-anchors on the new
today. See [Configuration](pages/ExtensionConfiguration.md).
