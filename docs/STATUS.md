# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-29

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope agreed: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0003.
- An empty app builds and opens on a virtual phone on the computer (`docs/howto/build.md`). It is not on the real phone yet: the signing key does not exist.
- Oldest Android supported: 8.0.
- Current milestone: 1a, usable at the gym, on branch `feat/usable-at-the-gym` (local, not pushed).
- Test phone: Android 16, HyperOS 3. The rest countdown with the screen off is the main risk on it (`docs/knowledge/test-phone.md`).
- The app starts with an empty history: no FitNotes import.
- The real routines are in `private/routines.txt` (3 routines, 12 workouts, 32 exercises, 24 supersets), read from screenshots.
  They are loaded into the app through its restore file, not typed in.

## Next
0. The board misses three changes (GitHub request limit, 29 Dec): run `private/pending-board.sh`, then delete it and this item.
1. Card "Build tools and an empty app on the phone", in progress. Left: create the key (see below), `./gradlew assembleRelease`, open the app on the phone.
2. Card "Store the gym data": sets keep their unit (lb or kg); a set not filled in is distinct from a logged one.
3. Card "Exercise library": primary and secondary muscles; it must contain the 32 exercises of `private/routines.txt`, same names.

## Waiting for you
- Run `tools/create-signing-key.sh`, then copy `~/.mevsme/mevsme-release.jks` outside the computer.
- Turn on USB debugging on the phone, or ask for the APK as a file.

## Running
(nothing)
