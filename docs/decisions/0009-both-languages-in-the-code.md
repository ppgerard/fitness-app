# 0009 Each text is written in both languages where it is used
Date: 2026-12-29    Status: active
## Context
The app must exist in English and in French, with a choice in its settings. Its texts were written in the code of the screens. The usual way on Android is one resource file per language,
with a name for each text. The card first planned to move them there.
## Decision
A text is written `tr("English", "Français")` where it is used (`Language.kt`). The choice is stored outside the database. A test reads the code and fails when a text has no French.
## Alternatives
- Resource files: about 500 names to invent and to follow, and a text is no longer read where it is shown. They pay off with many languages or with translators who do not touch the code: neither is planned.
- The choice in the database, with the other settings: a notification can need the language before the database is read, and a backup restored on another phone would change its language.
## Consequences
- A third language means a third argument everywhere: then, move to resource files.
- Only what Android itself shows (the name in the share window) stays in `src/res/values*/strings.xml`, in the language of the phone.
- The names of the exercises are written in the database at the first start, in the language of that moment. They belong to the user from then on: changing the language does not rename them.
