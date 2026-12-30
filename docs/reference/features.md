# Features
What the app must do, as agreed on 2026-12-29. Edited when the scope changes.

## All sports
- One app, one section per sport. The workout screen shows only gym functions.
- English; km, min/km. Weights in lb or kg: one setting for the app, which an exercise can override.
  A set keeps the unit it was entered in.
- No chart or screen relies on hue alone: line style, marker, label or position as well.
- The app starts empty and works for anybody: nothing in it is specific to one user.
- Calendar of all sports, and a summary of the week (sessions, time, distance). A tap on a day of the calendar opens what was done.
- Body weight over time: one a day at most, each kept in its unit. The curve is in the unit of the settings.
- Light or dark theme: as the phone, or chosen in the settings.
- Backup: manual export to a file, and restore from it. The home screen shows the age of the last export.

### Pain and injury log
- A pain has a body part, a side, a start date and a comment. It can be linked to a set, a workout, a run or a swim. The link says in words what it was, and stays true
  when the workout is corrected or deleted.
- After every later session, of any sport, the app asks whether it came back, until it is marked as resolved.
  The question is on the workout just finished; without an answer, it waits in the section Body until the next session.
- History by body part: when it started, when it came back, after what.

## Gym
- Several routines are stored, of 2 to 5 workouts each. One is active; switching keeps everything.
- You pick the workout; the list shows when each was last done. A workout can also start empty, without a routine: a "Free workout".
- An exercise has two choices. Load: weight, or bodyweight (then the weight of a set is optional, added or assisted). Count: reps or time.
  They are fixed once a set is logged. A set also records the RIR.
- Supersets: exercises done in alternation, usually with a short rest between them. Their numbers of sets may differ (3 and 2).
  Exercises and sets can be done and logged in any order: the app does not point at the next one.
  They are shown by a bracket and labels (A1, A2), never by colour alone.
- A routine sets the number of sets of each exercise; the same exercise can have another number in another workout.
  During a workout, sets can be added and removed, and an exercise replaced (the list opens filtered on its main muscle), without changing the routine.
- In a live workout, an exercise folds once all its sets are checked. A tap opens it again.
- A workout still open after 3 hours: a notification asks if it is finished. It then ends at the last set logged.
- A routine opens locked: it changes only after "Edit" is pressed.
- Last time's sets and comments are shown while logging. They come from the same workout only: an exercise done first in one workout and last in
  another does not compare. A free workout has no last time. No target, no suggestion.
- Past workouts are listed. One opens locked; "Edit" lets you correct its sets and comments, add or remove sets and exercises, or delete it.
- One history per exercise, shared by all routines. It tells the workout and the place in it. A workout opens it; the list and the routines open the page of the
  exercise, locked, with "Edit" and "History".
- Every logged set counts: warm-up sets are not logged. A set that was never filled in is not a logged set.

### Rest
- One countdown on the workout screen, started by hand. Logging a set never starts it.
- Its time is editable, with +10 s and -10 s buttons, before and during the countdown. It keeps the last time used.
- It alerts at the end, with the screen off too. The rest taken is not recorded.

### Comments
- On a set of a workout ("pain here", "stopped because..."): shown at the next workout.
- Pinned on an exercise or on one of its sets (seat height, ...): stays until changed, and is editable from the workout screen.
- The pinned machine setup belongs to the exercise, so all routines share it.

### Progress
- Personal records: best weight for each number of reps, in any workout. A beaten one is announced when the set is checked, and the finished workout shows them all;
  the first time of an exercise beats nothing. The history of an exercise lists its records.
- Estimated 1RM per exercise over time, from sets of 10 reps at most (`../knowledge/strength-formulas.md`). Not for bodyweight and timed exercises.
- Weekly sets per muscle: 1 for each primary muscle of the exercise, 0.5 for each secondary one. A week starts on Monday. The open workout is not counted.
- Muscles are pre-filled for common exercises and editable.

## Running
- Import of the watch's FIT files (`../knowledge/watch-data.md`).
- One run: summary, splits per km, curves (pace, heart rate, altitude), map, intervals and laps.
- Progress: best times by distance, weekly distance and time, pace against heart rate, time in heart rate zones.
- VMA: from a 6-minute test, VMA in km/h = metres / 100. Estimated from best times in between, and marked as an estimate.
  Interval paces are given as a percentage of VMA. VO2max is shown next to it, as about 3.5 x VMA.
  Both formulas need a cited source before they are implemented.
- Runs are recorded, not planned.

## Swimming
- Pool only: distance, time, pace per 100 m, weekly totals, best times.
- The stroke is selected by hand.
