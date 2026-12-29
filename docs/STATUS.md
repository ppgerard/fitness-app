# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0003.
- No code yet. Java 21 is installed on the computer; the Android build tools are not (a few GB; 31 GB free on 29 Dec).
- Current milestone: 1a, usable at the gym, on branch `feat/usable-at-the-gym` (local, not pushed; docs only so far).
- Test phone: Android 16, HyperOS 3. The rest countdown with the screen off is the main risk on it (`docs/knowledge/test-phone.md`).
- The FitNotes export is in `private/`, its format in `docs/knowledge/fitnotes-csv.md`.
- The real routines are in `private/routines.txt` (3 routines, 12 workouts, 32 exercises, 24 supersets), read from screenshots.
  They are loaded into the app through its restore file, not typed in.

## Next
1. Card "Build tools and an empty app on the phone": install the tools, choose the oldest Android version supported, create the signing key,
   build with one command, open the app on the phone.
2. Card "Store the gym data": sets keep their unit (lb or kg); a set not filled in is distinct from a logged one.
3. Card "Exercise library": primary and secondary muscles; it must contain the 32 exercises of `private/routines.txt`, same names.

## Waiting for you
- Before the first install: say if you want another package name than `io.github.ppgerard.mevsme`. It is permanent.
- FitNotes, needed for milestone 1b only: were the 23 empty sets (0 x 0) done without entering the numbers? If so they can be imported as
  "done, weight unknown". Are the three workouts (24 Nov to 2 Dec) the whole history? If not, export again into `private/`.
- Check the superset pairs in `private/routines.txt`: they were read from colour bars.
- On the board, once: view name > Layout > Board, grouped by Status.

## Running
(nothing)
