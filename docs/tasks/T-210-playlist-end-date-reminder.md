# T-210 – Playlist end date with reminder notification

## Goal
The maintainer asks for an end date per playlist and a notification before it runs out.

## Decisions (approved plan, defaults taken)
- Reminder steps: 7 days, 1 day and the day of the end; once after the end.
- Xtream: the provider's end date (T-201) is offered as a button, never stored by itself.
- Transfer and sync: the date travels with the playlist (additive JSON key `expiry`; older versions ignore it).
- Texts: translated into all 16 app languages in `DictT210.kt` (registered in `Lang.kt` via `loadT210Texts()`), drafted by the assistant; "Apply" follows the label of each language's dictionary.
- Input: quick steps ("+1 Week", "+1 Month", "+1 Year", "No date"). No calendar picker, because the app has no material3 date picker.

## Affected files
- `PlaylistExpiryLogic.kt` (new, pure): day arithmetic, reminder steps.
- `PlaylistExpiry.kt` (new): storage in the "ipvio" preferences under the playlist key, daily worker, notification channel `ipvio_expiry`.
- `PlaylistEditDialog.kt`: `ExpiryEditor`, draft state apart from `PlaylistManageLogic.Draft`, saved on "Apply".
- `PlaylistStore.kt`: remove, re-address (`replaceAddress`), `exportLists` / `importLists`.
- `MainActivity.kt`: schedules the daily job at start.
- Test `PlaylistExpiryLogicTest.kt` (9 tests).
- `DictT210.kt` (new, translations) and `Lang.kt` (one call `loadT210Texts()`).
- `docs/BEHAVIOUR-REGISTER.md` B-204, CHANGELOG, `docs/tasks/TRANSLATION-QUEUE.md`.

## Not changed
- No existing key or file name. Playlist data format only gets the optional `expiry` key in transfer/sync.
- Backup file (`Backup.kt` NAMES) untouched: the date lives in the "ipvio" file, which travels with the playlist list.

## Risks
- The reminder is a local job (WorkManager, about daily). Android may delay it (battery saving, Doze).
- Notifications on Android 13+ need the permission; without it nothing is shown (as for new episodes).
- An Xtream date shown as a button depends on the playlist page having read it first.
- Dates are whole days in the device zone; a wrong device clock moves the reminder.

## Tests
- JVM `PlaylistExpiryLogicTest`: 9 tests, **run** with the Kotlin compiler found in `/opt/gradle-8.14.3/lib` and JUnit 4.13.2 (no Gradle). All passed.
- Android files (`PlaylistExpiry.kt`, dialog, `PlaylistStore.kt`, `MainActivity.kt`): **not compiled** (no Android SDK here). Device steps in B-204.

## Status
Implemented on branch `claude/playlist-expiry-reminder`, not compiled for Android, not device tested.
