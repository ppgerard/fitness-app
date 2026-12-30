# 0005 One table of sessions for all sports, and the file of a run kept in the database
Date: 2026-12-29    Status: active
## Context
Running needs the calendar, the weekly summary, the pain log and the backup, which all existed for the gym.
A FIT file holds far more than the totals: a point each second, laps, pauses.
## Decision
- A run is a row of the same `session` table as a workout, with its sport, plus its totals in a table of its own.
- The original FIT file is stored, compressed, in the database. The totals, best times and time at each heart rate are computed once, at the import;
  the route, curves, laps and kilometres are read again from the file each time the run is opened.
## Alternatives
- One table for each sport: the calendar, the week and the pains would each have to know every sport.
- One row for each second: hundreds of thousands of rows a year, and what the app does not read yet would be lost.
- Files next to the database: the backup would no longer be one file (0004).
## Consequences
- Swimming takes the same path: a session, its own totals, its file.
- A new curve needs no new import. A new total does: it has to be computed again from the stored files.
- A file weighs about 1.5 KB per minute of run (measured on one Suunto file): about 15 MB a year for 3 hours a week, in each export.
- A file above 1.9 MB compressed, about 20 hours of run, is refused: Android cannot read a larger row.
