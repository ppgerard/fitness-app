# Interface rules
Last verified: 2026-12-29

Modelled on the most used gym apps (Hevy, Strong, FitNotes), from general knowledge of them: a search gave no precise source on their layouts.

- Main sections in a bar at the bottom; main action of a screen in a large button at the bottom right, within reach of the thumb.
- White (or dark grey) cards on a neutral background. Light or dark as the phone, or as chosen in the settings. Colours, fonts and shapes: `ui/Theme.kt`.
- Each sport has its accent: blue for the gym and the rest of the app, burnt orange for the running pages (`RunTheme`), dark green for the swimming pages (`SwimTheme`). Each measure has its colour and its icon
  (heart, footprints, mountain). A colour never comes without its icon or its name.
- Fonts: Figtree for the text, Barlow Semi Condensed for the titles and the large numbers, both free (licences in `src/assets/licences/`). A unit is written smaller than its number.
- Numbers of the same kind use `Total` (`ui/Parts.kt`): large number, name under it, aligned to the left.
- Every screen uses `Page`, and `Empty` when it has nothing to show (`ui/Screens.kt`).
- Never colour alone. A choice among a few is a dark pill, light in the dark theme, with bold text (`Segments`). A primary muscle is full and marked "1"; a secondary one is an outline and marked "½".
- The body drawing (`gym/ui/BodyMap.kt`) shows muscles wherever they matter: exercise list, exercise, weekly sets.
- No animation between screens.
- A text is written `tr("English", "Français")` (decision 0009). French says "tu", and is longer: a label under a number holds about 13 characters in large text ("Un pas", not "Longueur du pas").
  The same word everywhere: séance (workout), programme (routine), série (set), course (run), nage (swim), style (stroke), cadence (step rate), allure (pace).
  The space before ? ! : ; % and the curved apostrophe are added by `tr`. A plural goes through `count`: French has no plural at 0. Dates go through `dates`.
- Names are searched and put in order without their accents (`plain`): the database puts "Écarté" after Z, and "ecarte" found nothing (2026-12-30).
- Check a new screen in French too: Settings > Language.
- Check each screen with large text too (`adb shell settings put system font_scale 1.3`, `wm density 520`): the real phone writes larger than the virtual one,
  and cut the label of a button (2026-12-29). A one-line label uses `OneLine` (`ui/Parts.kt`), which shrinks instead of losing a word.
- The icon of a "New" button carries its label: the button hides its text from screen readers.
- Workout screen: one line per set, last time's values next to it, a large check mark to log it. The boxes propose last time's values in grey:
  a check without typing logs them. RIR is never proposed. No mark on the next set: the order of the exercises is free.
- Under the number of a set, a bubble opens its comment: outlined when empty, full with lines once written. The number alone in a circle opened it before, and nothing told so (2026-12-29).
  It shares the place of the number: one more column would squeeze the boxes in large text.
- Touching a number selects it, so that typing replaces it.
- A tap on the name of an exercise opens its page (list, routines), or its history (a workout, live or past): there, the past sets are what is looked for.
  Only a folded exercise opens its sets instead.
- A chart (`ui/Chart.kt`) shows one series, with round values on one axis. The average, drawn as a dashed line, and the best stay written above it.
  A finger on the chart shows the value under it in a bubble, which has its own room and covers nothing. The value used to replace the average: disliked (2026-12-29).
- Dashes are drawn as a path (`drawDashes`): before Android 9, a straight line ignores them (seen on Android 8.0, 2026-12-30).
- Columns (weekly distance) start at 0. A pace goes up when it gets faster.
- What concerns the body and not one sport (weight, pains) has its own section, "Body". One screen enters a value and lists the past ones: a tap on one corrects it.
- The question about a pain has one answer among three: "It hurt", "No pain", "Healed". "It is resolved" used to stand apart from Yes and No: two answers to one question, unclear (2026-12-29).
- Calendar (`ui/Calendar.kt`): one month at a time, the last one with a session first. A disc is a workout, a ring is a run, a wave under the number is a swim, and they combine: shapes, so
  that they read without colours (checked in greyscale, in both themes). Today is underlined. A tap on a day shows its sessions under the calendar, on the same page; the same tap again shows the whole month.
- The totals over months are periods that end today, not months of the calendar: on the 2nd of a month, the last month is still full.
- In a list of several sports, an icon tells the sport, with its name.
- A run (`run/ui/RunScreen.kt`): the map fills the top, a sheet with the numbers comes over it. The order is the one asked by the user (`reference/features.md`).
  The buttons come only with the details, which would push them from under the finger.
- On the map, the start is a circle, the end a square, the kilometres are numbered. The fingers move it only on the whole screen: on the page, they scroll.
- Map styles tried: OpenFreeMap "liberty" for light; "fiord" for dark, since the roads of "dark" hardly show.
- The bars of the kilometres are speeds from 0, the pace is written on them, and the fastest one is full, darker, in bold. A name on it ("fastest km") was tried and dropped: too much.
- A card shows once all its data is read. The workout cards grew in three steps when the app opened, and a tap on "Start" in that instant was lost (found by a test, 2026-12-29).
- An estimated VMA is written "≈" and "estimated", with the run it comes from: it is never read as a test.
- The bars of the weekly sets keep one order, with the muscles at 0: two weeks compare at a glance, and a muscle left out shows. The number is at the end of the bar.
- The history of an exercise has two parts, Workouts (first, for a workout) and Records (1RM curve, best weights).
- "Finish" stays on the screen: it becomes the past workout, locked, with the records beaten. There is no separate summary screen.
- A list keeps its place when something comes above it: do not draw one before its order is known.
- What answers to a tap stays where it is, on and off, with the same words. The switch "Trail run" made a card come and go above it, so that the next tap missed it, or hit another switch (2026-12-29).
  A switch is a whole line (`Choice` in `ui/Parts.kt`).
- What follows in time slides (`ui/Slides.kt`): right for what is before. The arrows stay, as nothing shows that a page slides. A finger on a chart reads the chart, it does not slide the page.
  The two pages of History do not slide: there, the months and the periods do. Columns (distance per week) are tapped to be read, so that a slide on them shows the weeks before; all the pages share one scale.
- A button says what it acts on: "Switch routine" and "Edit routine", under "Active routine". "View" and "Change" said nothing.
- "Same muscles first" was tried for Replace and dropped: the usual list, already filtered, is simpler.
- A set is slid to the left or right to remove it, with "Undo". It takes 40 % of the width, and shows when releasing will remove it.
  Written by hand (`Removable` in `SessionScreen.kt`): with the slide of the library, a number field keeps the move for itself.
- A routine and its workouts open locked, without any control that changes them. "Edit" unlocks, "Done" locks. An empty one opens unlocked.
- A past workout opens locked too, with its sets as text. "Edit" gives the same lines as a live workout, without the rest countdown; its weights are in the unit of the app, as everywhere.
- A logged set that is typed over is stored when its line is left, with or without the check mark: a correction is not lost by going back.
- The settings hold choices only. A link to the settings of the phone shows only when something is blocked there.
- Do not ask for the height of the lines in advance (`IntrinsicSize`) around parts that slide: with the slide of the library, the screen froze.
- What is logged is saved at once. What is planned or described waits for "Save": the exercise form, a workout of a routine (a change by mistake there spoils every next workout, 2026-12-29).
  The name of a routine and the order of its workouts are still saved at once.
- A superset is made in a window, not in a menu: the menu had four entries, which only knew the next exercise ("not very intuitive", 2026-12-29). The number in front of each exercise is its place; tapped again, it goes last.
  The way in is on the superset itself ("Edit superset"), under the exercises of a routine, and in the menu of each exercise.
- A weight converted from the other unit is shown to the tenth and never proposed in a box: no plates make 132.3 lb. Corrected on another field, the set keeps the weight that was typed.
- The menu of an exercise in a workout holds what cannot be done elsewhere: "Remove the last set" (a set is slid away) and "Pin a note" (written on the exercise) were taken out as useless (2026-12-29).
- The star of the muscle groups (`ui/Star.kt`) puts face to face what balances: chest and back, shoulders and legs, arms and abs. Each branch has its number, so the shape is never read alone. Not on one workout, which is uneven on purpose.
- What cannot be undone asks first, and the button says what it does ("Replace", "Delete").
- The icon comes from `tools/logo.jpg`, by `tools/make-icon.py`. It reads at 1 cm and in greyscale. A closer crop on the heads was tried: it loses the muscles.
- Tabs: six fit on a phone of 375 dp with large text. Their names share one size, the largest at which the longest one fits.

## No fap tracker (`body/ui/NoFapScreen.kt`)
What the page shows comes from what is known to help, or to harm:
- A visible unbroken run of days makes people go on, a broken one makes them stop, more so when they blame themselves: Silverman and Barasch, "On or Off Track: How (Broken) Streaks Affect
  Consumer Decisions", J. Consumer Research 49, 2023 (https://udspace.udel.edu/items/42ce576b-8e1f-429a-8541-e29e48dbcfbb, summaries read). Hence the chain of days, and what stays after a relapse.
- Guilt after one lapse makes the next one more likely (the "abstinence violation effect" of Marlatt and Gordon). Hence no word of blame.
- An urge is watched like a wave, without following it: a usual exercise of relapse prevention (https://depts.washington.edu/abrc/mbrp/reprints/MBRPAlcoholSUDs2005.pdf). The ten minutes are a choice:
  no source was found for how long an urge lasts, so the page does not say that it will be over by then. No effect on the body is promised either.
- The days held are full, a relapse is an empty ring: the eye goes to what was done.
