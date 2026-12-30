# Status

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-30

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0010.
- **0.16.0 is the first public release** (https://github.com/ppgerard/fitness-app/releases/latest), for the user and two friends. The repo is public.
  - Gym, running, swimming, no fap, in French or in English (decision 0009). The app tells when a new version is out.
  - The automatic import is in every build, with a personal key (decision 0010). The website asks for a sign-in page instead: it may cut the access. The page is for later, in a card of "Not now".
- The name of the app stays out of the README, the guides and the release page. It is in the code, in the other docs and in the history.
- Checked by the user on the real phone: 0.15.1, and the automatic import with a true account.
- Checked: all the tests, also as on Android 8, 12 and 13 for 0.15.0. On virtual phones with Android 16 and 8.0: first start, update from 0.7.0 with its data kept, a workout, the rest, an export, a file imported, the map.
- The routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/to-phone/mevsme-routines.db`, to load with Settings > Restore. `MeVsMe-fake-data.db`, next to it, fills the test app with invented data.
- Database version 15 since 0.13.0: an older version of the app cannot open the data of a newer one, nor its backups.
- Checked on the published file: a stranger can download it, and an older copy of the app tells that it is there. It installs over that copy and keeps its data.
- Not proven:
  - the download of a new version from the app on a real phone: to look at with the next release;
  - a phone of another brand;
  - a pool swim and a trail run recorded by the watch: no file was read (`docs/knowledge/watch-data.md`);
  - a full workout on the real phone (closes 1a), the reminder after 3 hours there, two weeks of use without FitNotes (closes 1b).

## Next
1. A few weeks of use, by the user and two friends. Their remarks make the next version (`docs/howto/release.md`).

## Waiting for you
- Send your friends the link of the guide: https://github.com/ppgerard/fitness-app/blob/main/INSTALL.fr.md
- A licence for the code. Without one, others can read it but not reuse it: nothing to do if that suits you.
- Delete the local branches already merged:
  `git branch -d feat/usable-at-the-gym feat/running feat/swimming feat/no-fap feat/remarks-0.12 feat/automatic-import feat/remarks-0.13 feat/open-to-friends feat/french feat/first-release`

## Running
(nothing)
