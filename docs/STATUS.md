# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0006.
- Four local branches, not pushed, each on top of the one before: `feat/usable-at-the-gym` (0.7.0), `feat/running` (0.9.0), `feat/swimming` (0.10.0), `feat/no-fap` (0.12.0).
- Milestones 1a and 1b (gym): all the code is done. Your remarks on 0.7.0 are done on `feat/running`.
- Milestone 2 (running): all the code is done, your remarks on 0.8.1 included. A real run of the watch reads right.
- From running on, the app is built as "MeVsMe test", which sits next to the real one with its own data (`docs/howto/build.md`).
- Milestone 3 (swimming): all the code is done, checked on two public pool files and on invented swims.
- The no fap tracker is done, made to motivate (goals, own reason, help with an urge). Runs and swims can be entered by hand. 159 tests pass. With three years of invented data (828 workouts, 396 runs), every page shows in about half a second on the virtual phone.
- Not proven:
  - a pool swim recorded by the watch: no file was read. How it writes the rests is the open question (`docs/knowledge/watch-data.md`);
  - a trail run recorded by the watch: the app relies on the FIT format, no real file was read;
  - sharing a run straight from the Suunto app to MeVsMe;
  - the map on the real phone;
  - a full workout on the real phone (closes 1a), the reminder after 3 hours there, two weeks of use without FitNotes (closes 1b).
- The real routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/mevsme-routines.db`, to load with Settings > Restore.
- Database version 7 in 0.7.0, 10 in 0.9.0, 11 in 0.10.0, 12 in 0.11.0, 13 in 0.12.0: an older version of the app cannot open the data of a newer one, nor its backups.
- Oldest Android supported: 8.0. The app starts with an empty history: no FitNotes import.

## Next
1. Remarks on 0.12.0, which holds all of the above. `private/to-phone/MeVsMe-fake-data.db` fills the test app with invented data (Settings > Restore).
2. "Test Health Connect", with the real phone: the only automatic way without an account nor a subscription.
3. "First release", once running is accepted and on your word. Before it: the right to use the picture of the icon, and the name given to the map server (decision 0006).
4. A real pool swim of the watch (card in "Waiting"): the watch never recorded one so far.

## Choices made, to confirm or change
- MeVsMe test is a third app, signed and fast like the real one, so that running can be tried without touching your workouts.
- The map comes from OpenFreeMap: free, no account, no key. Its server sees the area of the run, not the route nor the name of the app. A setting turns it off.
- Trail runs are runs. They are left out of the best times, the VMA, the metres per heartbeat and the step rate over time.
- In the calendar, a workout is a disc, a run a ring, a swim a wave under the number. They combine on the same day.
- The time of a swim is the time spent swimming; the rests are told apart. A best time counts the rests inside it. The best times are kept for each stroke, which you choose.
- "1, 3, 6, 12 months" end today, instead of following the months of the calendar.
- "Pace against heart rate" is one number, the metres run per heartbeat, on a curve.
- The last 6-minute test gives the VMA, unless a later run gives a higher estimate. Estimates use the best times of the last 90 days.
- A run is stored with its original file (decision 0005): about 15 MB a year for 3 hours a week.
- By hand, a run or a swim has a day but no hour, and counts for the best times over its whole distance only.
- No fap: a goal once reached stays after a relapse. No notification, as the tracker is private.

## Waiting for you
- Remarks on 0.12.0.
- Heart rate zones: from your anaerobic threshold (advised, `docs/knowledge/running-formulas.md`), those of the app, or those of the watch? (card in "Not now")
- Health Connect: is the Suunto app in the list of the phone, and what does it write there?
- Merge the gym once accepted: `git switch main && git merge --no-ff feat/usable-at-the-gym && git push`
- Then, in this order, the same with `feat/running`, `feat/swimming` and `feat/no-fap`.

## Running
(nothing)
