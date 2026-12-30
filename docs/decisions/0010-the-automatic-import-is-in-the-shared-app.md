# 0010 The automatic import is in the shared app, with a personal key
Date: 2026-12-30    Status: active
## Context
0008 left the automatic import out of the shared app until it has a sign-in page, as the terms of intervals.icu ask of an app made for several users
(https://www.intervals.icu/api-terms/, 3.1 and 8.2, in force from 2026-12-31). The app is for three people, and the user wants the import for them too.
## Decision
The import is in every build, and the switch `automatic_import` is gone. Each user types the key of their own account, which only reads their own runs and swims.
## Alternatives
- Keep 0008: two of the three users would export each file by hand until the app is registered.
- A build with the import for one user only: the next shared version would take it away.
## Consequences
- The website may cut the access of the app (16.1). The files can still be shared by hand, and nothing stored is lost.
- The sign-in page stays the way to follow the terms: it comes as soon as the app is registered, and before the app goes to more people.
