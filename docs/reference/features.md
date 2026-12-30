# Features
What the app must do, as agreed on 2026-12-29. Edited when the scope changes.

## All sports
- One app, one section per sport. The workout screen shows only gym functions.
- English or French: as the phone, or chosen in the settings. Dates, numbers and notifications follow. What you typed stays as typed; the exercises that come with the app keep
  the names of the language of the first start.
- km, min/km. Weights in lb or kg: one setting for the app, which an exercise can override.
  Every weight shows in that unit, the past ones too, so that they compare. A set is stored as it was typed: going back to its unit gives the same number.
- No chart or screen relies on hue alone: line style, marker, label or position as well.
- The app starts empty and works for anybody: nothing in it is specific to one user.
- What follows in time slides with a finger, and has arrows: the weeks of the runs and swims, the months of the calendars, the periods of the totals. So do two pages side by side (Runs and Progress).
- Calendar of all sports, one month at a time. A workout, a run and a swim have different shapes, and all show on the same day. A tap on a day lists what was done under the calendar.
- Totals of each sport (sessions, time, sets or distance) over a week, or 1, 3, 6 or 12 months, with the periods before. Over months, also per week on average.
- Each tab can be hidden in the settings, except the last one. Its data stays.
- Body weight over time: one a day at most. The list and the curve are in the unit of the settings.
- Light or dark theme: as the phone, or chosen in the settings.
- Backup: manual export to a file, and restore from it. Once there is one, the home screen shows its age.
- About, in the settings: the version, a button for the last one, and the licences of what the app contains.
- New version: once a day the app asks GitHub which one is the last. A newer one shows above the tabs, with a button to download its file; it can be put off for a week, and leaves its place to a workout in progress.

### Pain and injury log
- A pain has a body part, a side, a start date and a comment. It can be linked to a set, a workout, a run or a swim. The link says in words what it was, and stays true
  when the workout is corrected or deleted.
- After every later session, of any sport, the app asks how it was: it hurt, no pain, or healed. One answer; "healed" ends the pain, and the app stops asking.
  The question is on the workout just finished, on the run or on the swim, and in the section Body until the next session. The answer can be corrected.
- History by body part: when it started, how it was with each session, when it healed.

### No fap tracker
- In the section Body, once it is switched on in the settings. It must motivate: the days since the last relapse, the next goal (1 day to 1 year, then each year), one sentence for the day.
- What is reached stays after a relapse: the goals, the longest time, the days held among the last 30. The words never blame.
- Your reason shows on the page and when it is hard. One is there from the start, to put in your own words.
- "I feel an urge": ten minutes to wait, a disc to breathe with, your reason, things to do instead. The urges held are counted.
- A calendar where the days held make a chain. A tap on a day logs a relapse there, or removes it. One a day at most.

## Gym
- Several routines are stored, of 2 to 5 workouts each. One is active; switching keeps everything.
- You pick the workout; the list shows when each was last done. A workout can also start empty, without a routine: a "Free workout".
- An exercise has two choices. Load: weight, or bodyweight (then the weight of a set is optional, added or assisted). Count: reps or time.
  They are fixed once a set is logged. A set also records the RIR.
- Supersets: exercises done in alternation, usually with a short rest between them. Their numbers of sets may differ (3 and 2).
  Exercises and sets can be done and logged in any order: the app does not point at the next one.
  They are shown by a bracket and labels (A1, A2), never by colour alone. One window makes and changes them, in a routine and in a workout being done or past:
  the exercises are tapped in the order they are done. In a workout, the routine does not change.
- A routine sets the number of sets of each exercise; the same exercise can have another number in another workout.
  During a workout, sets can be added and removed, and an exercise replaced (the list opens filtered on its main muscle), without changing the routine.
- In a live workout, an exercise folds once all its sets are checked. A tap opens it again.
- A workout still open after 3 hours: a notification asks if it is finished. It then ends at the last set logged.
- A routine opens locked: it changes only after "Edit" is pressed. What is changed in one of its workouts is stored by "Save" only; leaving without it asks.
- A workout of a routine shows its sets per muscle, which follow what is edited. A routine shows those of all its workouts, and how they are shared between the muscle groups, as a star.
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
- Pinned on an exercise or on one of its sets (seat height, ...): stays until changed, and shows in the workout. The one of an exercise is written on its page, "Edit the exercise"; the one of a set, with its comment.
- The pinned machine setup belongs to the exercise, so all routines share it.

### Progress
- Personal records: heaviest weight for each number of reps, in any workout; a set is left out when a longer one has as much weight. A beaten one is announced when the set is checked, and the finished workout shows them all;
  the first time of an exercise beats nothing. The history of an exercise lists its records.
- Estimated 1RM per exercise over time, from sets of 10 reps at most (`../knowledge/strength-formulas.md`). Not for bodyweight and timed exercises.
- Sets per muscle, over a week or per week over some months: 1 for each primary muscle of the exercise, 0.5 for each secondary one. A week starts on Monday. The open workout is not counted.
  Above them, a star shows the share of each muscle group: chest, shoulders, arms, back, legs, abs. A set counts once in a group.
- Muscles are pre-filled for common exercises and editable.

## Running
- Automatic import, once it is set up: the new runs and swims of the watch come each time the app opens, through the website intervals.icu (decisions 0007 and 0010). Later, a sign-in page instead of a typed key.
- Import of the watch's FIT files (`../knowledge/watch-data.md`): several at once with "Add", or one shared or opened from another app. The same run twice is stored once.
- One run, in this order: map, totals, kilometres (or laps), pace, heart rate, step rate, heart rate zones, altitude, VMA. On each curve, the average and the best stay visible.
  The step rate (steps per minute of both legs) shows on each lap and each kilometre too, and the length of a step in the totals.
  The map is downloaded (decision 0006), opens on the whole screen, and can be turned off: the route is then drawn alone.
  Laps show their percent of the VMA. A run of the watch can be deleted, not corrected.
- Without the watch, a run is entered by hand: day, distance, time, average heart rate if known, trail or not. It can be corrected. It counts in the calendar, the totals and the weeks,
  and in the best times only when its distance is one of the list (up to 2 % longer), as nothing is known of its parts.
- Progress: distance of each week, 12 weeks at a time, back to the first run; best times by distance (400 m to the marathon), each with its run;
  pace against heart rate, as metres per heartbeat; mean step rate of each run; time in heart rate zones over 4 weeks.
  The zones are those set on the watch, read from its last file. When it does not tell them, they start at 50 to 90 % of the highest heart rate, which comes from the runs, or is typed.
- VMA: from a 6-minute test, VMA in km/h = metres / 100. The app finds the fastest 6 minutes of a run; you say it was a test.
  Estimated from best times in between, and marked as an estimate. VO2max is shown next to it, as about 3.5 x VMA.
  Interval paces are a table of times for 200 m, 400 m and 1 km, from 60 to 120 % of VMA.
- Trail runs are runs: they count in the calendar, the totals, the weeks and the heart rate zones. They are left out of what hills distort: best times, VMA, metres per heartbeat
  and step rate over time. The file of the watch says it is a trail; a switch on the run corrects it.
- Formulas and sources: `../knowledge/running-formulas.md`.
- Runs are recorded, not planned.

## Swimming
- Import of the watch's FIT files, from the same buttons as the runs: the app sees which sport a file holds. Pool swims only.
- One swim: distance, time spent swimming, pace per 100 m, pool, rest, then its sets (what is swum between two rests, each with its pace, time and rest) and the pace
  every 50 m. A swim of the watch can be deleted, not corrected.
- Without the watch, a swim is entered by hand: day, distance, time, stroke. Same rules as for a run.
- The stroke is selected by hand, one for the whole swim, or "Mixed". The app never guesses it, not even from the watch.
- Progress: distance of each week, 12 weeks at a time; best times of each stroke over 50, 100, 200, 400, 800, 1000 and 1500 m, each with its swim. They are made of whole lengths of the pool.
