# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0005.
- Two local branches, not pushed: `feat/usable-at-the-gym` (gym, version 0.7.0) and, on top of it, `feat/running` (running, version 0.8.1).
- Milestones 1a and 1b (gym): all the code is done. 0.7.0 is signed, and its file is on the real phone.
- Milestone 2 (running): import of FIT files, one run in detail, calendar, week and pain log, progress, VMA and interval paces, step rate. 117 tests pass.
  Built as a separate app, "MeVsMe test", which sits next to the real one with its own data (`docs/howto/build.md`). Its file, 0.8.1, is on the real phone.
- Not proven:
  - a real file of the Suunto 9 Peak Pro. Only public sample files were read, one of them from an older Suunto (`docs/knowledge/watch-data.md`);
  - sharing a run from the Suunto app to MeVsMe;
  - a full workout on the real phone (closes 1a), the reminder after 3 hours there, two weeks of use without FitNotes (closes 1b).
- The real routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/mevsme-routines.db`, to load with Settings > Restore.
- Database version 7 in 0.7.0, 9 in 0.8.1: an older version of the app cannot open the data of a newer one, nor its backups.
- Oldest Android supported: 8.0. The app starts with an empty history: no FitNotes import.

## Next
1. A real run in MeVsMe test, compared with the Suunto app. This closes "Import a run from a FIT file".
2. Remarks on 0.7.0 from real workouts, and on running.
3. "Test Health Connect", with the real phone.
4. "First release", once running is accepted and on your word. Before it: check the history for personal data, and the right to use the picture of the icon.
5. Milestone 3 (swimming): needs a FIT file of a real pool swim in `private/fit/`.

## Decided while you were away
- MeVsMe test is a third app, signed and fast like the real one, so that running can be tried without touching your workouts.
- The route is drawn without a map behind it. A map needs internet, which the app does not use, and sends the area of the run to a map server.
- "Pace against heart rate" is one number, the metres run per heartbeat, on a curve.
- Heart rate zones start at 50, 60, 70, 80 and 90 % of the highest heart rate held for 10 seconds in your runs. You can type another highest one.
- The last 6-minute test gives the VMA, unless a later run gives a higher estimate. Estimates use the best times of the last 90 days.
- The laps of a run show their percent of the VMA.
- History: its first part is now called "Months" instead of "Workouts", since it holds runs too.
- A run is stored with its original file (decision 0005): about 15 MB a year for 3 hours a week.

## Waiting for you
- On the phone, install `MeVsMe-0.7.0.apk` (update of the real app) and `MeVsMe-test-0.8.1.apk` (new app). `MeVsMe-test-0.8.0.apk` lacks the step rate: ignore or delete it.
  To have your data in the test app: Export in MeVsMe, then Restore in MeVsMe test.
- Export one or two runs from the Suunto app as FIT files, and put a copy in `private/fit/`.
- Decide: a map behind the route, with internet, or not.
- Merge the gym once accepted: `git switch main && git merge --no-ff feat/usable-at-the-gym && git push`
- Then running once accepted: `git switch main && git merge --no-ff feat/running && git push`

## Running
(nothing)
