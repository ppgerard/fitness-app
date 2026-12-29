# 0002 Watch data comes in as FIT files
Date: 2026-12-29    Status: active
## Context
The runs are in the Suunto app. Its cloud API excludes personal use and the Strava API needs a subscription (`../knowledge/watch-data.md`).
## Decision
The app imports FIT files exported from the Suunto app.
## Alternatives
- Health Connect: could be automatic, but what the Suunto app writes there is unknown. It is tested in milestone 2 and added if it is good enough.
- Strava API: a subscription, and terms that change.
## Consequences
- A few taps per run.
- Any watch that exports FIT files can be supported.
- Revisit if the Health Connect test shows complete data.
