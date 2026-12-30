# Status: MeVsMe

Board: https://github.com/users/ppgerard/projects/2
Updated: 2026-12-30

## Goal
Log and follow gym, running and swimming in one Android app that keeps all data on the phone.

## Where we are
- Scope: `docs/reference/features.md`. Milestones: `docs/ROADMAP.md`. Decisions 0001 to 0009.
- The code of the gym, running, swimming, no fap and automatic import is done, merged into `main` and pushed (0.14.1).
- Version 0.15.0 is ready for friends, on the branch `feat/french` (which holds `feat/open-to-friends` too), not merged:
  - the whole app in French or in English, as the phone or as chosen in the settings (decision 0009);
  - the install guide in both languages (`INSTALL.md`, `INSTALL.fr.md`); version, last version and licences in the settings;
  - without the automatic import, which the website allows only with a sign-in page (decision 0008). "MeVsMe test" keeps it.
- Checked: 183 tests, also as on Android 8, 12 and 13. On virtual phones with Android 16 and 8.0: first start, update from 0.7.0 with its data kept, a workout, the rest, an export, a file imported, the map; the main pages in French, in large text.
- The routines (3 routines, 12 workouts, 32 exercises, 24 supersets) are in `private/to-phone/mevsme-routines.db`, to load with Settings > Restore. `MeVsMe-fake-data.db`, next to it, fills the test app with invented data.
- Database version 7 in 0.7.0, 15 since 0.13.0: an older version of the app cannot open the data of a newer one, nor its backups.
- Not proven:
  - 0.15.0 on the real phone, and on a phone of another brand;
  - the automatic import with a true account;
  - a pool swim and a trail run recorded by the watch: no file was read (`docs/knowledge/watch-data.md`);
  - sharing a run straight from the Suunto app to MeVsMe;
  - a full workout on the real phone (closes 1a), the reminder after 3 hours there, two weeks of use without FitNotes (closes 1b).

## Next
1. Your word on "Waiting for you", then the release.
2. The remarks of the friends.
3. The sign-in page of intervals.icu, once the app is registered there.

## Waiting for you
Try `private/to-phone/MeVsMe-0.15.0.apk` first: it installs over 0.7.0 and keeps its data. Then, in this order:
1. Merge and push: `git switch main && git merge --no-ff feat/french && git push`
2. Make the repo public, so that friends can open the page. Everybody then sees the code and its whole history (searched: no personal data, no address, no key):
   `gh repo edit ppgerard/fitness-app --visibility public --accept-visibility-change-consequences`
3. Publish the release: `gh release create v0.15.0 private/to-phone/MeVsMe-0.15.0.apk --target main --title "MeVsMe 0.15.0" --notes-file private/release-notes-0.15.0.md`
4. Send friends the link of the guide: https://github.com/ppgerard/fitness-app/blob/main/INSTALL.fr.md

When you like:
- Register the app at https://intervals.icu/oauth/apply, for the automatic import of the shared app. It asks for your contact details and a word on privacy: only you can send it.
- The automatic import with your own account, in MeVsMe test.
- A licence for the code. Without one, others can read it but not reuse it: nothing to do if that suits you.
- Delete the local branches already merged:
  `git branch -d feat/usable-at-the-gym feat/running feat/swimming feat/no-fap feat/remarks-0.12 feat/automatic-import feat/remarks-0.13`

## Decided while you were away
- French says "tu". A routine is a "programme", a set a "série", a swim a "nage".
- The exercises that come with the app take the language of the first start. Yours keep their names.
- The body drawing stays as it is; the muscular ones wait in a card.
- 0.15.0 also corrects two faults found during the night: on Android 12, a rest could close the app if its right to alarms was taken away; "Écarté" came after Z in the list of exercises, and "ecarte" did not find it.
- A second virtual phone, with Android 8.0 (`docs/howto/build.md`), takes 3.2 GB of the disk, plus its own data.

## Running
(nothing)
