# Test Connection

## Overview
Confirms the connection is usable. In stub mode there is nothing to reach over the network, so this
proves the thing actually worth proving: that the canned data set built cleanly and is anchored on
today. It is also what the Setup tab's **Test Connection** button runs.

## Request Details
- **Area**: Setup
- **Type**: `QUERY_SYSTEM`
- **External API**: none — in-memory, no outbound call

## Input Parameters
None.

## Output Parameters
| Parameter | Type | Description |
|---|---|---|
| Success | Switch | `true` when the data set is ready. |
| Mode | Text | The configured Mode, `stub` or `sdk`. |
| Scenario Seed | Text | The configured Scenario Seed, exactly as typed. |
| Result Code | Text | `OK` or `UNAVAILABLE`. |
| Result Message | Text | What happened, in words. |

## Example
**Input**: none
**Output**: `Success` = `true`, `Mode` = `stub`, `Scenario Seed` = `default`, `Result Code` = `OK`,
`Result Message` = "Stub mode, Scenario Seed 'default', data anchored on 2027-01-04 through
2027-01-24."

## Error Handling
- **`UNAVAILABLE`** — either `Mode = sdk` (the real SDK is not implemented yet) or the `sdk-down`
  Scenario Seed is active. The `Result Message` says which. Set Mode back to `stub`, or change the
  seed — see [Configuration](pages/ExtensionConfiguration.md).

## Related Requests
- [Health Check](pages/health-check.md) — the same check with record counts and the horizon dates.
