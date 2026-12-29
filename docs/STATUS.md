# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0003.
- An empty app builds, opens on a virtual phone on the computer, and is signed with the real key (`docs/howto/build.md`). It is not on the real phone yet.
- Oldest Android supported: 8.0.
- Current milestone: 1a, usable at the gym, on branch `feat/usable-at-the-gym` (local, not pushed).
- Test phone: Android 16, HyperOS 3. The rest countdown with the screen off is the main risk on it (`docs/knowledge/test-phone.md`).
- The app starts with an empty history: no FitNotes import.
- The real routines are in `private/routines.txt` (3 routines, 12 workouts, 32 exercises, 24 supersets), read from screenshots.
  They are loaded into the app through its restore file, not typed in.

## Next
0. The board misses three changes (GitHub request limit, 29 Dec): run `private/pending-board.sh`, then delete it and this item.
1. Card "Build tools and an empty app on the phone", in progress. Left: open the signed APK on the phone.
2. Card "Store the gym data": sets keep their unit (lb or kg); a set not filled in is distinct from a logged one.
3. Card "Exercise library": primary and secondary muscles; it must contain the 32 exercises of `private/routines.txt`, same names.

## Waiting for you
- Unlock the phone and set its USB mode to "File transfer", so that the APK can be copied to it.
- Confirm where the second copy of the signing key is.

## Running
(nothing)
