# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0004.
- Milestones 1a (usable at the gym) and 1b (gym complete): all the code is done, on branch `feat/usable-at-the-gym` (local, not pushed). Version 0.7.0, signed, built.
- New in 0.7.0: records and estimated 1RM (`docs/knowledge/strength-formulas.md`), weekly sets per muscle, calendar and weekly summary, body weight, pain log.
- Not proven: a full workout on the real phone (closes 1a); the reminder after 3 hours on the real phone; the parts of 0.7.0 with real data (checked on the virtual phone with invented workouts);
  two weeks of use without going back to FitNotes (closes 1b).
- On the real phone since 0.2.1: the rest alert with the screen off and the timer on the lock screen work (`docs/knowledge/test-phone.md`).
- The real routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/mevsme-routines.db`, to load with Settings > Restore.
- Database version 7 since 0.7.0 (body weight, pains): an older version of the app cannot open it, nor a backup made with it.
- Oldest Android supported: 8.0. The app starts with an empty history: no FitNotes import.

## Next
1. Remarks on 0.7.0, from real workouts. This also closes 1a.
2. Card "First release": it publishes the app on GitHub, so it waits for your word. Before it: check the history for personal data, and the right to use the picture of the icon.
3. Milestone 2 (running): needs a real FIT file exported from the Suunto app into `private/`, and the real phone for Health Connect.

## Waiting for you
- Merge the branch once the interface is accepted: `git switch main && git merge --no-ff feat/usable-at-the-gym && git push`.

## Running
(nothing)
