# FitNotes CSV export
Last verified: 2026-12-29, on one real export (private, not in the repo).

- UTF-8 without BOM, comma-separated, one row per set, in the order of the workout.
- Columns: `Date` (YYYY-MM-DD), `Exercise`, `Category`, `Weight`, `Weight Unit`, `Reps`, `Distance`, `Distance Unit`, `Time`.
- `Weight Unit` is `lbs` in this export. The export holds no routines, RIR, comments, supersets or time of day.
- `Category` is one body region (Chest, Back, Shoulders, Abs): too coarse for primary and secondary muscles, which come from the exercise library.
- Sets created but never filled in are exported as weight 0.0 and reps 0. They must not become real sets without the user's agreement.
- Unknown: how kg, timed and distance exercises are written; none in this export.
