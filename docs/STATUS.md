# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0006.
- Four local branches, not pushed, each on top of the one before: `feat/usable-at-the-gym` (gym, version 0.7.0), `feat/running` (running, 0.9.0), `feat/swimming` (swimming, 0.10.0),
  `feat/no-fap` (the tracker, 0.11.0).
- Milestones 1a and 1b (gym): all the code is done. Your remarks on 0.7.0 (periods, day under the calendar) and the choice of the tabs are done on `feat/running`, so they come with 0.9.0.
- Milestone 2 (running): all the code is done, your remarks on 0.8.1 included. A real run of the watch reads right.
  Built as a separate app, "MeVsMe test", which sits next to the real one with its own data (`docs/howto/build.md`).
- Milestone 3 (swimming): all the code is done, checked on two public pool files and on invented swims.
- The no fap tracker is done. 144 tests pass.
- Not proven:
  - a pool swim recorded by the watch: no file was read. How it writes the rests is the open question (`docs/knowledge/watch-data.md`);
  - a trail run recorded by the watch: the app relies on the FIT format, no real file was read;
  - sharing a run straight from the Suunto app to MeVsMe;
  - the map on the real phone;
  - a full workout on the real phone (closes 1a), the reminder after 3 hours there, two weeks of use without FitNotes (closes 1b).
- The real routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/mevsme-routines.db`, to load with Settings > Restore.
- Database version 7 in 0.7.0, 10 in 0.9.0, 11 in 0.10.0, 12 in 0.11.0: an older version of the app cannot open the data of a newer one, nor its backups.
- Oldest Android supported: 8.0. The app starts with an empty history: no FitNotes import.

## Next
1. Remarks on 0.11.0, which holds all of the above.
2. "Test Health Connect", with the real phone.
3. "First release", once running is accepted and on your word. Before it: check the history for personal data, the right to use the picture of the icon,
   and the name that the app gives to the map server (decision 0006).
4. A real pool swim of the watch (card in "Waiting").

## Decided while you were away
- MeVsMe test is a third app, signed and fast like the real one, so that running can be tried without touching your workouts.
- The map comes from OpenFreeMap: free, no account, no key. Its server sees the area of the run, not the route nor the name of the app. A setting turns it off.
- Trail runs are runs. They count in the calendar, the totals and the zones, not in the best times, the VMA, the metres per heartbeat and the step rate over time.
- In the calendar, a workout is a disc, a run a ring, a swim a wave under the number. They combine on the same day.
- Swimming has its own tab, so there are six. Any of them can be hidden in the settings.
- The time of a swim is the time spent swimming; the rests are told apart. A best time counts the rests inside it, as for a run.
- The stroke of a swim is empty until you choose it. The best times are kept for each stroke.
- The no fap tracker is in Body and off at first, as it is private: Settings > No fap tracker.
- Strokes per length and SWOLF are in the file but not shown: they are not in the features. Card in "Not now".
- "1, 3, 6, 12 months" end today, instead of following the months of the calendar. Over months, the sets per muscle are per week on average.
- Running pages are orange, the rest stays blue. New fonts in the whole app.
- "Pace against heart rate" is one number, the metres run per heartbeat, on a curve.
- Heart rate zones start at 50, 60, 70, 80 and 90 % of the highest heart rate held for 10 seconds in your runs. You can type another highest one. Your watch uses other limits.
- The last 6-minute test gives the VMA, unless a later run gives a higher estimate. Estimates use the best times of the last 90 days.
- A run is stored with its original file (decision 0005): about 15 MB a year for 3 hours a week.

## Waiting for you
- Plug in the phone (File transfer), or copy `private/to-phone/MeVsMe-test-0.11.0.apk` to it yourself, and install it over MeVsMe test: your runs stay.
- A pool swim exported from the Suunto app as a FIT file, in Downloads.
- Heart rate zones: keep those of the app, or take the limits set on your watch, which are in its files? (card in "Not now")
- Merge the gym once accepted: `git switch main && git merge --no-ff feat/usable-at-the-gym && git push`
- Then running once accepted: `git switch main && git merge --no-ff feat/running && git push`
- Then swimming once accepted: `git switch main && git merge --no-ff feat/swimming && git push`
- Then the tracker once accepted: `git switch main && git merge --no-ff feat/no-fap && git push`

## Running
(nothing)
