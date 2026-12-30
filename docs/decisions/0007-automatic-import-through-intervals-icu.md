# 0007 New runs and swims come by themselves through intervals.icu
Date: 2026-12-29    Status: active
## Context
The user wants the runs and swims of the watch without exporting each file (0002). Suunto does not open its server to personal use, and Strava asks for a paid
subscription, for each user (`../knowledge/watch-data.md`). intervals.icu is a free website that receives the files from Suunto, Garmin, Polar and others,
and gives them back as they are through a documented interface.
## Decision
- The app reads the account of the user on intervals.icu each time it shows: the list of the activities, then the file of each new run or swim. It writes nothing there.
- The files go through the same import as before. What was read is listed in the database: a run that is deleted stays deleted, and a restored backup knows what it lacks.
- The user types a personal API key. It stays in the private storage of the app, out of the database and so out of the backups.
- It is off until it is set up. Sharing a file and entering by hand stay.
## Alternatives
- Health Connect: no account, but nothing says what the Suunto app writes there, and probably not the route. Still to test.
- Strava: paid, and it does not give the file.
- An import in the background: it needs a permanent task, for data that is only looked at with the app open.
## Consequences
- The runs also pass through the server of intervals.icu, in the account of the user. Without it, nothing changes.
- Once the app is shared, the key has to go: the terms of the website (https://www.intervals.icu/api-terms/, 3.1) want an app for several people to use its sign-in page (OAuth),
  for which the app must be registered. The sign-in works without a secret in the app ("public client" with PKCE), so a public repo is no obstacle.
- If the website closes or changes, the files can still be shared by hand.
