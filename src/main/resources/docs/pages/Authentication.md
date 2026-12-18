# Authentication

> **Nothing is authenticated in this build.** While `Mode` is `stub` the extension makes **no
> outbound network call of any kind** — every answer comes from a canned in-memory data set. No
> token is acquired, no credential is sent anywhere, and no secret is ever written to a log. The
> credential fields exist so the Setup tab does not change shape when the real Vitalant Scheduling
> SDK arrives at the end of January 2027.

All credentials are collected on the standard **Setup** tab. There is no separate Authentication
tab: this extension uses Krista's token/credential pattern, where the connection fields themselves
are the authentication configuration.

## Choosing a mechanism

The **Auth Type** field selects which credential set applies. Four mechanisms are offered, because
the Vitalant scheduling service is expected to accept any of them:

| Auth Type | Fields it uses | What it will mean once the SDK is wired in |
|---|---|---|
| `ApiKey` | **API Key** (secured) | A pre-issued key sent on every request. |
| `OauthClientCredentials` | **Client Id**, **Client Secret** (secured), **Token URL** | Machine-to-machine: the extension exchanges the id and secret for a bearer token. |
| `OauthInteractive` | **Client Id**, **Client Secret** (secured), **Authorization URL**, **Token URL** | A person authorises in a browser once and the extension holds the resulting token. |
| `BasicAuth` | **Username**, **Password** (secured) | HTTP basic authentication. |

**Base URL** and **Environment** (`dev` / `prod`) apply to all four.

Saving the connection rejects an Auth Type outside this list. It does **not** require the matching
credentials to be filled in, because in stub mode they are not used — they become required when the
SDK implementation lands.

## What is deliberately not built yet

Interactive OAuth normally needs a live browser redirect and a token exchange with the identity
provider. Building that now would contradict this extension's defining constraint — no outbound
network calls in stub mode — so the `OauthInteractive` option currently collects its configuration
without performing a token exchange. The live flow is part of the January SDK work, together with
the other three mechanisms.

## Secrets

**API Key**, **Client Secret** and **Password** are declared as secured fields, so Krista encrypts
them at rest and masks them in the UI. The extension logs connection changes at INFO but logs only
Mode, Scenario Seed and Environment — never a credential.

## Verifying the connection

Run **Test Connection** on the Setup tab, or the
[Test Connection](pages/test-connection.md) catalog request in the Setup area. In stub mode it
proves the thing actually worth proving: that the canned data set built cleanly and is anchored on
today. See [Configuration](pages/ExtensionConfiguration.md) for every field, and
[Overview](pages/overview.md) for the `Result Code` contract.
