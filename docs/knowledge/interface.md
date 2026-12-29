# Interface rules
Last verified: 2026-12-29

Modelled on the most used gym apps (Hevy, Strong, FitNotes), from general knowledge of them: a search gave no precise source on their layouts.

- Main sections in a bar at the bottom; main action of a screen in a large button at the bottom right, within reach of the thumb.
- White (or dark grey) cards on a neutral background, one blue accent. Light or dark as the phone, or as chosen in the settings. Colours and shapes: `ui/Theme.kt`.
- Every screen uses `Page`, and `Empty` when it has nothing to show (`ui/Screens.kt`).
- Never colour alone. A choice has a check mark. A primary muscle is full and marked "1"; a secondary one is an outline and marked "½".
- The body drawing (`gym/ui/BodyMap.kt`) shows muscles wherever they matter: exercise list, exercise, weekly sets.
- No animation between screens.
- Check each screen with large text too (`adb shell settings put system font_scale 1.3`, `wm density 520`): the real phone writes larger than the virtual one,
  and cut the label of a button (2026-12-29). A one-line label uses `OneLine` (`ui/Parts.kt`), which shrinks instead of losing a word.
- The icon of a "New" button carries its label: the button hides its text from screen readers.
- Workout screen: one line per set, last time's values next to it, a large check mark to log it. The boxes propose last time's values in grey:
  a check without typing logs them. RIR is never proposed. No mark on the next set: the order of the exercises is free.
- Touching a number selects it, so that typing replaces it.
- A tap on the name of an exercise opens its page (list, routines), or its history (a workout, live or past): there, the past sets are what is looked for.
  Only a folded exercise opens its sets instead.
- A chart (`ui/Chart.kt`) shows one series in the accent colour, with round values on one axis. The value of the last point is written above it;
  a touch writes the one under the finger instead. No number on every point.
- Columns (weekly distance) start at 0, and this week is told until another one is touched. A pace goes up when it gets faster.
- What concerns the body and not one sport (weight, pains) has its own section, "Body". One screen enters a value and lists the past ones: a tap on one corrects it.
- The question about a pain has two buttons, No and Yes, and can be corrected. "It is resolved" stands apart: a pain that did not come back once is not over.
- Calendar (`ui/Calendar.kt`): one per month, above the sessions of that month. A day with a workout or a run is a full circle with a bold number, today an outline.
- In a list of several sports, an icon tells the sport, with its name.
- A run (`run/ui/RunScreen.kt`): totals at once, then route, curves, laps, kilometres. The buttons come only with the details, which would push them from under the finger.
- The route is drawn without a map behind: a map needs internet, which the app does not use. The start is a circle, the end a square, the kilometres are numbered.
- An estimated VMA is written "≈" and "estimated", with the run it comes from: it is never read as a test.
- The bars of the weekly sets keep one order, with the muscles at 0: two weeks compare at a glance, and a muscle left out shows. The number is at the end of the bar.
- The history of an exercise has two parts, Workouts (first, for a workout) and Records (1RM curve, best weights).
- "Finish" stays on the screen: it becomes the past workout, locked, with the records beaten. There is no separate summary screen.
- A list keeps its place when something comes above it: do not draw one before its order is known.
- "Same muscles first" was tried for Replace and dropped: the usual list, already filtered, is simpler.
- A set is slid to the left or right to remove it, with "Undo". It takes 40 % of the width, and shows when releasing will remove it.
  Written by hand (`Removable` in `SessionScreen.kt`): with the slide of the library, a number field keeps the move for itself.
- A routine and its workouts open locked, without any control that changes them. "Edit" unlocks, "Done" locks. An empty one opens unlocked.
- A past workout opens locked too, with its sets as text. "Edit" gives the same lines as a live workout, without the rest countdown; its sets keep the unit they were logged in.
- A logged set that is typed over is stored when its line is left, with or without the check mark: a correction is not lost by going back.
- The settings hold choices only. A link to the settings of the phone shows only when something is blocked there.
- Do not ask for the height of the lines in advance (`IntrinsicSize`) around parts that slide: with the slide of the library, the screen froze.
- Every change is saved at once; only the exercise form has a Save button.
- What cannot be undone asks first, and the button says what it does ("Replace", "Delete").
- The icon comes from `tools/logo.jpg`, by `tools/make-icon.py`. It reads at 1 cm and in greyscale. A closer crop on the heads was tried: it loses the muscles.
