# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0004.
- Milestone 1a, usable at the gym: all its cards are done but the rest countdown, on branch `feat/usable-at-the-gym` (local, not pushed). The app holds routines with supersets,
  the workout with last time's sets, comments, the rest countdown, and export and restore. Version 0.2.1, signed, built.
- Checked on the virtual phone only (`docs/howto/build.md`). The real phone has 0.2.0, with the routines to load.
- The rest alert failed on the real phone with 0.2.0. 0.2.1 does it another way, to test there (`docs/knowledge/test-phone.md`).
- Not proven: a full workout on the real phone.
- The real routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/mevsme-routines.db`, to load with Settings > Restore.
- Past sessions cannot be viewed yet, only last time's sets: that is the calendar card of 1b.
- Oldest Android supported: 8.0. The app starts with an empty history: no FitNotes import.

## Next
1. Remarks on the interface, from the pictures, then from a real workout.
2. Install 0.2.1 on the real phone, test the rest alert and the timer on the lock screen, log a full workout: this closes milestone 1a.
3. Milestone 1b: the first card is "First release" or "Records and estimated 1RM".

## Waiting for you
- Merge the branch once the interface is accepted: `git switch main && git merge --no-ff feat/usable-at-the-gym && git push`.

## Running
(nothing)
