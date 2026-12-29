# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0004.
- Milestone 1a, usable at the gym: all its cards are done, on branch `feat/usable-at-the-gym` (local, not pushed). The app holds routines with supersets,
  the workout with last time's sets, comments, the rest countdown, the history of workouts, a light or dark theme, and export and restore. Version 0.6.1, signed, built.
- On the real phone since 0.2.1: the rest alert with the screen off and the timer on the lock screen work (`docs/knowledge/test-phone.md`).
- Not proven: a full workout on the real phone; the reminder after 3 hours on the real phone (it works on the virtual one, app closed and screen off).
- The real routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/mevsme-routines.db`, to load with Settings > Restore.
- Past workouts are listed, corrected and deleted in History (card of 1b, done). Their date and duration cannot be changed: a workout left open is recalled after 3 hours instead. The calendar is another card of 1b.
- Database version 5 since 0.5.0 (weight and time together): an older version of the app cannot open it, nor a backup made with it.
- Oldest Android supported: 8.0. The app starts with an empty history: no FitNotes import.

## Next
1. More remarks on the interface, from a real workout. Done in 0.3.0: locked routines, sets slid away, no mark on the next set, touched numbers selected.
   Done in 0.4.0: history, theme, "Rest alert" shown only when the notifications are off, "Core" renamed "Abs".
   Done in 0.5.0: load (weight or bodyweight) and count (reps or time) of an exercise, labels cut on a phone with large text.
   Done in 0.6.0: history of an exercise, empty workout, replace, folding, records at the end, reminder after 3 hours, last time's sets from the same workout.
   Done in 0.6.1: page of an exercise apart from its history, Replace opens the filtered list.
2. Log a full workout on the real phone: this closes milestone 1a.
3. Milestone 1b: the first card is "First release" or "Records and estimated 1RM".

## Waiting for you
- Merge the branch once the interface is accepted: `git switch main && git merge --no-ff feat/usable-at-the-gym && git push`.

## Running
(nothing)
