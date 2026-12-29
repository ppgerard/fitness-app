# 0001 One native Android app for all sports
Date: 2026-12-29    Status: active
## Context
Gym, running and later swimming, on one Android phone. The rest countdown must alert with the screen off, and the watch's files must open in the app.
Pain follow-up, calendar and body weight concern all sports.
## Decision
One app, written in Kotlin with Jetpack Compose, with a local database (Room). Each sport is a separate section of the code.
Package name: `io.github.ppgerard.mevsme`.
## Alternatives
- One app per sport: the pain follow-up and the calendar would each see only part of the data, and there would be several backups.
- A web app: less reliable for a countdown with the screen off, and no access to Health Connect.
- Flutter or React Native: useful for iPhone too, which is out of scope; one more layer to maintain.
## Consequences
- No iPhone version without rewriting the interface.
- The package name cannot change after the first install without reinstalling the app. The displayed name can.
