# T-483 – Function overview, how-to, FAQ and troubleshooting

## Goal
Users find every function, a short guide for each task, and a fix for each problem and error message. English only. The website is not part of this task.

## Changes
- `docs/FUNCTIONS.md` (new): all functions with place, default, needs and limits.
- `docs/HOW-TO.md` (new): step-by-step guides.
- `docs/TROUBLESHOOTING.md` (new): symptoms, every on-screen error message, who can fix it, how to report.
- `docs/FAQ.md`: extended and corrected. `docs/SETTINGS.md`, `docs/GOOGLE_DRIVE.md`, `docs/SUBTITLES.md`, `README.md`: old paths corrected, links added.
- `SearchScreen.kt`, `DictT483.kt` (new), `Lang.kt`: a series in the search is labelled "Series" (it said "Streak", because the key was shared with the sports tables) (approved by the maintainer).

## How it was checked
Every screen text of the app was read with its English translation, in the load order of `Lang.kt`. Places, defaults and limits were read in the code. Every bold label in the four documents was compared with the dictionaries by a script.

The documents were first written against `dev` before the redesign (as T-382, a number `dev` had taken meanwhile). After the redesign was merged they were checked again: a script listed every label that is no longer used or moved to another file, and the CHANGELOG of the redesign was read for changed operation (Appearance pages, quick settings, Boomer Mode, smart categories, downloads, player). Other statements were not read again in the code. Nothing was tested on a device for this task.

## Findings, not changed
1. Color keys: only the phone page can assign them. The app text says so, but there is no page in Settings.
2. Settings > Live TV says "press the red button": it means the round Record button. The red key of a remote does not record.
3. The storage tile is called "Memory" in English, which reads like RAM. "Storage" would be clearer (a key with two translations, `DictC.kt` and `DictE.kt`).
4. Security: a backup file and the Wi-Fi backup contain the check value of the parental PIN (`Backup.exportText`), although a restore ignores it. Four digits can be found from it quickly. Google Drive backups leave it out. Fixed in T-482, its own pull request.
5. Website: the guides "remote-keys" and "rewind-record" say that the red key records, and "google-drive" names the old place (now Settings > Backup).
6. `docs/FEATURES.md`: the rows were not re-checked one by one.

## Acceptance criteria
1. The search shows "Series" as the label of a series; sports tables still show "Streak".
2. The documents contain no German terms and no labels that do not exist.

## Risks
In German the search label is now a slightly longer word. Translations are not checked by native speakers.

## Test results
Gradle, on `dev` with the redesign and pull request #482: `:app:testDebugUnitTest` 3612 tests, 0 failed, 2 skipped; `:app:assembleDebug` built. `behaviour-check.sh`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`: clean. 135 links in the documents checked, 0 broken. Device: not run.

## Status
Implemented, waiting for review. Merge after pull request #484.
