# Implementation Plan — Vitalant Scheduling SDK

**Ecosystem / Domain:** Healthcare / Vitalant · **Version:** 1.0.0 · **Auth pattern:** A (primary)
**Package:** `app.krista.extensions.healthcare.vitalant.vitalantschedulingsdk`
**Module slug:** `vitalant-scheduling-sdk`

## Summary

A stand-in Krista extension that exposes Vitalant's appointment-scheduling capabilities now, before
Vitalant's real Java SDK exists (due end of January 2027). It makes **no outbound network calls**:
every request is answered from a deterministic in-memory data set generated relative to today, so
the Phase 2 Val conversations can be built, tested and demonstrated end to end and will not need to
change when the same nine requests are re-implemented against the real SDK.

Nine catalog requests (R1–R9) across three functional areas, plus the standard Setup area. Five
entities. Every request returns **Result Code** and **Result Message** alongside its payload so
conversations branch on the code rather than on a thrown exception; only transport failures throw,
and those map to `UNAVAILABLE`.

> **Request type naming.** The build request labels R1–R4, R6, R8, R9 as `READ_SYSTEM`. Krista's
> `CatalogRequest.Type` enum has exactly three values — `QUERY_SYSTEM`, `CHANGE_SYSTEM`,
> `WAIT_FOR_EVENT` (`krista-extension-scaffolding/references/annotations-cheatsheet.md:69`). The
> read-type requests are therefore declared `QUERY_SYSTEM`, which is the framework's name for the
> same thing. `CHANGE_SYSTEM` on Book and Cancel carries through exactly as written.

---

## Area: Setup

| Request | Inputs | Output | External endpoint | Reuse |
|---|---|---|---|---|
| Test Connection | — | `Success` (Boolean) + Result Code + Result Message | none — reports stub readiness; no network | New |
| Health Check | — | `Healthy` (Boolean) + Result Code + Result Message | none — in-memory store health, active seed, horizon end date | New |

## Area: Donor

| # | Request | Inputs | Output | External endpoint | Reuse |
|---|---|---|---|---|---|
| R1 | Get Eligibility | Donor Or Prospect ID (Text, req), Phlebotomy Type Code (Text, req) | `Entity(Eligibility)` + Result Code + Result Message | none — in-memory stub | New |
| R9 | Get Scheduling Context | Donor Or Prospect ID (Text, req) | `Entity(Donor Context)` + Result Code + Result Message | none — in-memory stub (R3 + R6 + R1 in one call) | New |

## Area: Sites

| # | Request | Inputs | Output | External endpoint | Reuse |
|---|---|---|---|---|---|
| R2 | Get Donation Sites | Date From (Date, req), Date To (Date, req), Phlebotomy Type Code (Text, opt), ZIP (Text, opt), City (Text, opt), State (Text, opt), Latitude (Number, opt), Longitude (Number, opt), Radius Miles (Number, opt, default 10), Site Type (PickOne Fixed/Mobile/Any, opt), Open To Public Only (Switch, opt, default true) | `[ Entity(Donation Site) ]` + `Count` + Result Code + Result Message | none — in-memory stub | New |
| R3 | Get Recent Donation Sites | Donor Or Prospect ID (Text, req) | `[ Entity(Donation Site) ]` + `Count` + Result Code + Result Message | none — in-memory stub | New |
| R8 | Get Donation Site By Code | Drive Or Sponsor Code (Text, req), Date (Date, opt) | `Entity(Donation Site)` + Result Code + Result Message | none — in-memory stub | New |
| R4 | Get Time Slots | Site ID (Text, req), Date From (Date, req), Date To (Date, req), Phlebotomy Type Code (Text, req) | `[ Entity(Time Slot) ]` + `Count` + Result Code + Result Message | none — in-memory stub | New |

## Area: Appointments

| # | Request | Inputs | Output | External endpoint | Reuse |
|---|---|---|---|---|---|
| R5 | Book Appointment | Donor Or Prospect ID (req), Site ID (req), Slot ID (req), Phlebotomy Type Code (req), Booking Source (Text, opt, default `Krista Voice`), Request Key (Text, req — idempotency) | `Entity(Appointment)` + Result Code + Result Message | none — in-memory stub | New |
| R6 | Get Donor Appointments | Donor Or Prospect ID (req) | `[ Entity(Appointment) ]` + `Count` + Result Code + Result Message | none — in-memory stub | New |
| R7 | Cancel Appointment | Appointment ID (req), Reason (Text, opt) | `Entity(Appointment)` + Result Code + Result Message | none — in-memory stub | New |

---

## Entities

| Entity | Notes |
|---|---|
| **Donation Site** | All 17 fields as specified, including Drive Code / Sponsor (mobile only), Operating Days (next 21 days the site is open) and Distance Miles (R2 radius searches only). |
| **Time Slot** | All 9 fields as specified. |
| **Appointment** | All 11 fields as specified. |
| **Eligibility** | All 7 fields as specified. |
| **Donor Context** | Donor ID, First/Last Name, ZIP, Preferred Language, plus Last Donation, Upcoming Appointments and Recent Sites. |

> **Why Donor Context's three composite fields are not nested entities.** `field-types.md` records a
> confirmed, tested defect: an `@Entity` class may never declare a field typed `Entity(X)` or
> `[ Entity(X) ]`. *Last Donation*, *Upcoming Appointments* and *Recent Sites* are therefore modelled
> as the multi-field inline-object form (`{ … }` / `[ { … } ]`), which is the documented fix and
> preserves every field name you specified verbatim. Only the carrier changes, not the field names
> or the data.

## Error contract

Every request declares `Result Code` (Text) and `Result Message` (Text) outputs. Codes used:
`OK`, `NOT_FOUND`, `INVALID_INPUT`, `TIMEOUT`, `UNAVAILABLE`, `SLOT_TAKEN`, `DUPLICATE_BOOKING`,
`NOT_SCHEDULABLE` — each request only emits the ones listed for it in the build request.

**R5 idempotency:** the same Request Key replayed returns the *same* Appointment with
`DUPLICATE_BOOKING` and books nothing further; a *different* Request Key against an already-booked
slot returns `SLOT_TAKEN`.

---

## Canned data set (Scenario Seed = `default`)

Generated relative to today so demos never go stale. Donors `D-1001` Maria Lopez · `D-1002` James
Carter · `D-1003` Ana Ruiz · `D-1004` Robert King · `D-1005` Lin Chen, exactly as specified; any
other ID returns `NOT_FOUND`. Six fixed sites (Mon–Sat 07:00–19:00, closed Sundays; `FS-MESA` also
closed Wednesdays; `FS-GLENDALE` offers `WB`/`PR` only) and four mobile drives. Slots on every
operating day, 15-minute starts 07:00–18:45, capacity 2, with the three specified exceptions
(`FS-SCOTTSDALE` first open `WB` slot 3 days out at 09:00; `FS-TEMPE` tomorrow 10:00–12:00 fully
booked and 15:00–17:00 flagged `High`; `FS-PHOENIX-CENTRAL` James's 10:30 slot `Booked = 2`).
Eligibility intervals `WB` +56d, `PLT` +7d, `PLS` +28d, `PR` +112d; `Clinical` for `D-1004`
regardless of type. Distance from a ZIP-centroid table (straight-line); unknown ZIP → nearest by
state, `Distance Miles` = 25. Bookings and cancellations persist in a thread-safe in-memory store
for the life of the connection and reset when it restarts or the Scenario Seed changes.

**Scenario seeds honoured:** `default`, `slot-taken`, `timeout-book`, `sdk-down`, `no-sites`.

### Decisions taken from your answers

| Question | Your answer → what gets built |
|---|---|
| R2 with no location input | All open sites matching the date/type filters, **Distance Miles left empty, sorted by Site ID**, Result Code `OK`. |
| `Mode = sdk` | **Every request returns `UNAVAILABLE`** with a Result Message saying the SDK is not yet wired. Test Connection reports the same. |
| Phlebotomy code set | Exactly **`WB`, `PLT`, `PLS`, `PR`** — so "all types" on a fixed site means these four. |
| R4 past the 21-day horizon | **Silently clamped**, returns `OK` with whatever slots exist. |
| `slot-taken` seed | **Per Slot ID**: the first attempt on a given Slot ID returns `SLOT_TAKEN`; a retry on a *different* Slot ID succeeds. |
| Mobile drive hours | You asked me to pick. Proposed below — say the word if you'd rather have different times. |

**Mobile drive hours (my choice — please sanity-check):** `MD-GLENDALE-HS` 09:00–14:00 (as you
specified, 8 days out) · `MD-ASU-TEMPE` 10:00–16:00 (3 days out) · `MD-ACME-PRIVATE` 09:00–15:00
(5 days out) · `MD-TUCSON-MALL` 11:00–17:00 (12 days out). These are spread across morning, midday
and afternoon on purpose, so the AM / midday / PM conversation branch has something to work with at
a mobile drive and not only at `FS-TEMPE`.

---

## Authentication

The wizard's confirmed answer was **`api-key, oauth2-client-credentials, oauth2-interactive, basic`** —
all four. The Setup tab therefore carries an **Auth Type** `@Field.PickOne` selecting which credential
fields apply, following the ServiceNow precedent in `authentication-patterns.md` (`@Field.PickOne(name
= "AuthType", values = {"Oauth", "BasicAuth"})`). Primary pattern recorded as **A** (`api-key`, the
first mechanism listed).

Setup-tab fields:

| Field | Purpose |
|---|---|
| Base URL | from the build request — the future SDK endpoint |
| Environment (`dev` / `prod`) | from the build request |
| **Mode** (`stub` / `sdk`, default `stub`) | from the build request — stub control |
| **Scenario Seed** (Text, default `default`) | from the build request — stub control |
| Auth Type (`ApiKey` / `OauthClientCredentials` / `OauthInteractive` / `BasicAuth`) | selects which credentials below apply |
| API Key (secured) | `api-key` |
| Client Id, Client Secret (secured) | `oauth2-client-credentials` and `oauth2-interactive` — Client Id/Secret are the two the build request already listed |
| Authorization URL, Token URL | `oauth2-interactive` |
| Username, Password (secured) | `basic` |

> ⚠️ **Two things to confirm here.**
> 1. **This is more credential surface than the build request asked for.** Section 1 lists only Base
>    URL, Client Id, Client Secret, Environment, Mode and Scenario Seed. The wizard answer is
>    authoritative over my reading of the docs, so all four mechanisms are exposed — but if you only
>    ever intend client-credentials against the real SDK, say so and the extra fields come out.
> 2. **No credential is exercised in this build.** The build request states plainly that stub mode
>    makes no outbound network calls, so while `Mode = stub` nothing authenticates: the fields are
>    collected, validated as optional, and stored for the January re-implementation. In particular I
>    am **not** wiring a live 3-legged OAuth token exchange (ScribeJava callback resource), because
>    doing so would contradict the no-network constraint. The Setup tab is shaped for all four
>    mechanisms; the live plumbing lands with the real SDK.

## Capabilities

| Capability | Enabled | Why |
|---|---|---|
| Entity search | No | Not requested; the canned data is a demo fixture, not a searchable system of record. |
| Webhooks / `WAIT_FOR_EVENT` | No | Nothing pushes to Krista; the stub is request/response only. |
| MCP (`tool = true`) | No | The consumers are Krista conversations, not AI agents. Easy to flip on later. |
| Solutions tab | No | Not requested. |
| File handling | No | No request uploads or downloads anything. |

## Domain reuse

`domain-catalog.json` returned **`found: false`** for Healthcare / Vitalant — the ecosystem/domain is
brand new and has nothing published to reuse, so no per-item reuse review was needed and **every one
of the 5 entities and 9 requests is net new**. Nothing was excluded from scope.

Entity names are kept vendor-agnostic (*Donation Site*, *Time Slot*, *Appointment*, *Eligibility*,
*Donor Context* — no `Vitalant ` prefix) precisely so the real-SDK extension in January, and any
later Vitalant extension in this domain, reuses these rather than minting near-duplicates. This also
protects acceptance criterion: the conversations must not change when the implementation swaps.

---

## Tests

Pure-Java unit tests per `krista-extension-testing`. The three the build request names explicitly are
covered, plus the rest of the acceptance criteria:

- **R5 idempotency** — same Request Key → same Appointment + `DUPLICATE_BOOKING`, no second booking;
  different key on a booked slot → `SLOT_TAKEN`; concurrent booking of one slot → exactly one winner.
- **R4 range filtering** — every open slot across the whole range; `Available = true` only; clamping
  past the 21-day horizon.
- **Closed days** — no slots on any Sunday; no slots for `FS-MESA` on a Wednesday, and `FS-MESA`'s
  `Operating Days` excludes Wednesdays.
- Acceptance walk-through as a single ordered test: R9 for `D-1001` → R4 for `FS-SCOTTSDALE` → R5 →
  R5 replay → R6 → R7 → R4 again.
- `ACME` → `Open To Public = false`; `GLENHS` → public with `WB`/`PR`.
- Each scenario seed's behaviour.

## Documentation & packaging

Docsify Documentation tab (`krista-extension-doc-writer`): home, configuration, authentication,
supported-requests, per-request pages, entities, release notes. A `@ChangeLog` line per request. A
**README listing every canned ID** — the five donors, six fixed sites, four drives and their codes —
so testers can read them aloud to Val. `CLAUDE.md` seeded at the module root.

---

## ⚠️ Placeholder IDs — must be replaced before deploy

The Healthcare / Vitalant domain is new to the catalog, so these compile but will **not bind** until
swapped for the real registered values:

| Placeholder | Needs |
|---|---|
| `@Domain` `domainId` | the registered `catEntryDomain_…` id for **Vitalant** |
| `ecosystemId` | the registered `catEntryEcosystem_…` id for **Healthcare** |
| `ecosystemVersion` | a stable value; loose per `placeholders.md` |

Request ids (`localDomainRequest_…`) and entity ids (`localDomainEntity_…`) are extension-local and
generated stably — those are correct as-is and need no replacement.

Also required: the extension must be registered to the **private catalog for POC workspace
`ws_0dbc8653-816e-4240-89cf-46f34680a9b8` only, never the Krista Global Catalog**, and it must stay
separate from the live Phase 1 *Vitalant Donor Info Extension* connection. That is a publish-time
action outside this build.

## ⚠️ One unresolved value — please confirm at approval

You answered the version question with *"Keep the build request's values: target Krista 3.7.4 /
GC-1.0.59"*, but that option also asked for the exact literals to pin and those weren't supplied.
These are two different axes and I can't resolve one from the other:

- **Your stated compatibility target:** Krista **3.7.4** / **GC-1.0.59** — carried verbatim into the
  docs and release notes as the target platform.
- **Two compile-time literals the code needs:** `@Containerize(baseImageVersion = …)` and the
  `krista-apis` / `extension-impl-anno-processors` pin. The skills state these as non-negotiables:
  `baseImageVersion = "3.6.2-sp3"` and both Gradle deps at the **same** version, **≥ 1.0.127**
  (`krista-extension-builder/SKILL.md`, `placeholders.md`).

**Unless you tell me otherwise, I will build with `baseImageVersion = "3.6.2-sp3"` and
`krista-apis` / `extension-impl-anno-processors` at `1.0.127`**, and record "Krista 3.7.4 /
GC-1.0.59" as the documented deployment target. I am flagging rather than quietly choosing because
nothing in the skills or your material maps 3.7.4 / GC-1.0.59 onto a base-image or API version — if
your appliance needs different literals, give them here and they go in verbatim.
