# MeVsMe

Android app to log and follow gym, running and swimming, with all data kept on the phone. No ads, no server, and no account needed.

- **Gym**: your routines, supersets, last time's sets while you log, a rest countdown that alerts with the screen off, records and estimated 1RM, sets per muscle.
- **Running**: import the FIT files of your watch. Map, pace, heart rate and its zones, step rate, best times, VMA and interval paces.
- **Swimming**: import your pool swims. Sets and rests, pace per 100 m, best times of each stroke.
- **All together**: one calendar, totals over a week to a year, body weight, and a log of pains that asks if they came back.

Each section can be hidden in the settings. Light and dark themes. The app is in English.

## Install
Needs Android 8.0 or newer.
1. On the phone, open the [releases](https://github.com/ppgerard/fitness-app/releases) and download the `.apk` file of the last one.
2. Open it. Android asks to allow installs from your browser: allow it, then confirm.
3. To update, install the newer file over the app: your data stays. **Do not uninstall it first: that deletes your data.**

Some countries ask for one more setting, see `docs/knowledge/android-distribution.md`.

## First steps
- **Gym**: in Workout, create a routine and its workouts, or start an empty workout.
- **Runs and swims**: export a FIT file from the app of your watch, then share it with MeVsMe, or save it and tap Add. Or let them come by themselves: Settings > Automatic import. Without the watch, enter them by hand. Read so far: files of Suunto and Garmin watches.
- **Backup**: your data is only on your phone. In Settings, export it to a file now and then, and keep that file somewhere else.

## What leaves the phone
Nothing that you log. Two things use the internet, and each can be off:
- the map behind a run: its area is downloaded from [OpenFreeMap](https://openfreemap.org), which then sees where it is;
- the automatic import, once you set it up: the app reads your account on [intervals.icu](https://intervals.icu), where your watch sends its files.

## Develop
Build and test: `docs/howto/`. What the app does, in full: `docs/reference/features.md`.
