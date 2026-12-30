# Fitness app

Android app to log and follow gym, running and swimming, with all data kept on the phone. No ads, no server, and no account needed.

- **Gym**: your routines, supersets, last time's sets while you log, a rest countdown that alerts with the screen off, records and estimated 1RM, sets per muscle.
- **Running**: import the FIT files of your watch. Map, pace, heart rate and its zones, step rate, best times, VMA and interval paces.
- **Swimming**: import your pool swims. Sets and rests, pace per 100 m, best times of each stroke.
- **All together**: one calendar, totals over a week to a year, body weight, and a log of pains that asks if they came back.

Each section can be hidden in the settings. Light and dark themes. In English and in French.

![A workout being logged, a run on its map, the balance of the muscle groups, and the calendar of all sports](docs/pictures/app.webp)

## Install
**[Download the last version](https://github.com/ppgerard/fitness-app/releases/latest)** on a phone with Android 8.0 or newer, and follow the guide: [English](INSTALL.md), [français](INSTALL.fr.md).
It also says how to update, how to keep your data safe, and how to give your opinion.

## What leaves the phone
Nothing that you log. The app uses the internet for the map behind a run: its area is downloaded from [OpenFreeMap](https://openfreemap.org), which then sees where it is. The settings turn it off.
Once a day it asks GitHub which version is the last, to tell you when there is a new one.
If you set up the automatic import, it also reads your new runs and swims from your account on [intervals.icu](https://intervals.icu). Your workouts are never sent there.

## Develop
Build and test: `docs/howto/`. What the app does, in full: `docs/reference/features.md`.
