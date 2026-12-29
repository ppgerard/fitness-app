# 0004 A backup is the database file itself
Date: 2026-12-29    Status: active
## Context
Data stays on the phone, with a manual export (0003). A lost or reinstalled phone must get everything back, also from a file made by an older version of the app.
## Decision
The export is a copy of the database file, read again after writing: only a complete file counts as an export.
A restore checks the file and upgrades it beside the data in use. It takes its place at the next start, before the database is opened. The data it replaces is kept once, to undo.
## Alternatives
- JSON or CSV: readable, but every table needs its own code to write, read and upgrade, and a forgotten column is lost without a sign.
- Restore into the open database: a failure half way would leave a mix of old and new data.
## Consequences
- Old backups go through the same tested database upgrades as the app, so those upgrades are never removed.
- A backup made by a newer version is refused: update the app first.
- The file opens with any SQLite tool, not with a spreadsheet. Revisit if a readable export is wanted.
