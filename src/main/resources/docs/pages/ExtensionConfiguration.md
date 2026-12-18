# Configuration

All configuration lives on the standard **Setup** tab of the connection. Every field is optional.

## Stub controls — the two that matter today

| Field | Values | Default | What it does |
|---|---|---|---|
| **Mode** | `stub`, `sdk` | `stub` | `stub` answers from the canned data set with no network call. `sdk` is reserved for the real Vitalant Scheduling SDK, which is not implemented yet — see below. |
| **Scenario Seed** | see table below | `default` | Selects which world the stub builds, so error branches can be rehearsed on demand. |

### Mode = sdk

The connection saves, but **every catalog request then returns `Result Code = UNAVAILABLE`** with a
message saying the SDK is not wired up yet. Setup-tab **Test Connection** fails for the same reason.
Set Mode back to `stub` to carry on. This is deliberate: it makes an accidental flip obvious rather
than silently changing behaviour.

### Scenario Seeds

| Seed | Behaviour |
|---|---|
| `default` | The canned data set in [Canned Test Data](pages/canned-data.md). |
| `slot-taken` | The first Slot ID anyone tries to book becomes "the taken slot" and keeps answering `SLOT_TAKEN`; every other Slot ID books normally. Rehearses "that time has just gone — shall I try the next one?" |
| `timeout-book` | [Book Appointment](pages/book-appointment.md) sleeps 9 seconds and then books. Rehearses the "timed out, go and check" path — the booking really is there afterwards. Every other request stays fast. |
| `sdk-down` | Every request returns `UNAVAILABLE`. |
| `no-sites` | [Get Donation Sites](pages/get-donation-sites.md) returns an empty list, still `OK`. |

Changing the Scenario Seed **rebuilds the data set and discards any bookings made so far** — a
different seed is a different world, so carrying bookings across would make the scenario behave
unpredictably. An unrecognised seed is rejected when you save the connection.

## Connection fields — reserved for the real SDK

These are collected now so the Setup tab does not change shape in January. **None of them is used in
this build**; nothing is authenticated and no outbound call is made.

| Field | Secured | Notes |
|---|---|---|
| Base URL | No | The future SDK endpoint. |
| Environment | No | `dev` or `prod`. |
| Auth Type | No | `ApiKey`, `OauthClientCredentials`, `OauthInteractive` or `BasicAuth` — selects which credentials below apply. |
| API Key | Yes | Auth Type = `ApiKey`. |
| Client Id | No | Auth Type = `OauthClientCredentials` or `OauthInteractive`. |
| Client Secret | Yes | Auth Type = `OauthClientCredentials` or `OauthInteractive`. |
| Authorization URL | No | Auth Type = `OauthInteractive`. |
| Token URL | No | Auth Type = `OauthClientCredentials` or `OauthInteractive`. |
| Username | No | Auth Type = `BasicAuth`. |
| Password | Yes | Auth Type = `BasicAuth`. |

See [Authentication](pages/Authentication.md) for what each mechanism will mean once the SDK is
wired in.

## Validation

Saving the connection is rejected if:

- **Mode** is anything other than `stub` or `sdk`;
- **Scenario Seed** is not one of the five values above;
- **Auth Type** is not one of the four values above.

Saving with `Mode = sdk` is allowed but logs a warning saying every request will return
`UNAVAILABLE`.

## Time zone

Every canned donation site is in Arizona, so the data set is anchored to **America/Phoenix**. "3 days
out at 09:00" means 09:00 at the donation centre, wherever the Krista appliance itself runs.

## Scheduling horizon

The stub generates **21 days** of schedule, starting today. A date range reaching past the horizon is
clamped to it silently and the `Result Message` says so — see
[Get Time Slots](pages/get-time-slots.md).
