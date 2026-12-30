# 0008 The shared app leaves out the automatic import until it has a sign-in page
Date: 2026-12-29    Status: superseded by 0010
## Context
The app is about to be given to friends. The automatic import (0007) asks each user to type a personal key of intervals.icu. The terms of that website
(https://www.intervals.icu/api-terms/, 3.1 and 8.2) allow a personal key for one's own data only: an app for several people must use the sign-in page.
## Decision
The release build hides the automatic import (`automatic_import` in `build.gradle.kts`). "MeVsMe test" and the debug app keep it, to test it with one's own account.
## Alternatives
- Wait for the sign-in page: the app must first be registered with the website, with no known delay. Friends would wait for a feature that few need.
- Leave it in: against the terms, and the access of everybody could be cut.
## Consequences
- Friends share the FIT file of a run, or enter it by hand.
- Once the app is registered, the sign-in replaces the key, and this switch goes.
