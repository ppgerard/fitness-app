# 0003 APK on GitHub releases, data only on the phone
Date: 2026-12-29    Status: active
## Context
The app must install without the Play Store, and friends may use it. Nobody wants to run a server.
## Decision
Each version is a signed APK attached to a GitHub release. The repo is private until milestone 1b is done. Data stays on the phone, with a manual export.
## Alternatives
- Play Store: account, fee and review, for a few users.
- Google's limited distribution account: kept in reserve if friends find the phone setting annoying (`../knowledge/android-distribution.md`).
- Automatic backup to Google Drive: safer, but not wanted.
## Consequences
- A lost phone loses everything since the last export; the home screen shows its age.
- The signing key is kept outside the repo, with a second copy elsewhere.
- No personal data in the repo, including test files.
