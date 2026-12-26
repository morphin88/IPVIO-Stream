# T-600 Guide data, identifier, reminders

## Goal
Fix S4-13 (rest), S4-22, S8-27, S8-22 and S8-30 of the audit without a visible change.

## Affected files
`Epg.kt`, `Catchup.kt`, `ProviderInfo.kt`, `PlaylistExpiry.kt`, `Live.kt`, new `ProviderUaLogic.kt`, `ExpiryMarkLogic.kt`, `ReminderAlarmLogic.kt`, three tests.

## Acceptance criteria and result
| Finding | Result |
|---|---|
| S4-13 (rest) identifier | Fixed: short guide, full table, XMLTV, catch-up and title information requests carry the identifier of their playlist (also of its backup servers). A refusal (400 to 499, not 429) is asked once more as before. Addresses of no playlist are unchanged. The category order and series requests of the finding were already fixed in T-580 |
| S4-22 reminder stored as sent without permission | Fixed |
| S8-27 reminder alarm repeats in front | Fixed: in front, a due reminder sets the alarm 60 s later, or earlier for another one |
| S8-22 pass after each publish | No change: `Xmltv` keeps only the live channels, so the pass is already over them only, on the background worker. The rest (waiting for a calm moment) is not worth a change in the guide core |

## Left out
- S8-30 (guide cache limit): a limit by number of shows would drop channels from the cache earlier, and shortening would cut descriptions. A dropped table is asked again, and if that fails, shows visible today are gone.
- S21-08: not part of this task.

## Risks
- A provider that answers 404 (or another 4xx) to a guide request is now asked twice.
- Before the playlists are first read by the guide, catch-up or title code, requests go out as before.

## Documentation needed
Shared files below. No website page is affected.

## Test results
`testDebugUnitTest assembleDebug`: 4,449 tests, 0 failed, 2 skipped. behaviour-check, ui-check, focus-check, untranslated-check, protected-check, english-check clean. Not tried with a provider or a device.

## Status
Done on `audit/night-2026-12-24-t600`.

## Texts for the shared files

### CHANGELOG.md
- The TV guide, catch-up and title information now use the identifier chosen for each playlist, so providers that refuse another one answer them.
- The "subscription ends" reminder is shown again after notifications are allowed, instead of counting as sent.
- Show reminders no longer wake the app again and again while it is open.

### docs/BEHAVIOUR-REGISTER.md
### B-880 Guide requests use the playlist's identifier; reminders are not lost (T-600)

- Expected: guide, catch-up and title information requests to a playlist's server carry that playlist's identifier, and are asked once more without it when refused. A subscription reminder counts as sent only when it could be shown. A show reminder due while the app is open does not loop the alarm, and still comes as a notification when the app is left first.
- Marker: `fun client(base: okhttp3.OkHttpClient): okhttp3.OkHttpClient = base.newBuilder().addInterceptor(identify).build()` in `app/src/main/java/com/ipvio/stream/Epg.kt`
- Marker: `val step = ExpiryMarkLogic.send(left, sent) { notify(c, url, left) } ?: continue` in `app/src/main/java/com/ipvio/stream/PlaylistExpiry.kt`
- Marker: `ReminderAlarmLogic.next(pruned.filter { it.key !in done }, now, leadMin * 60L, foreground)` in `app/src/main/java/com/ipvio/stream/Live.kt`
- Test steps (**not device tested**): 1. A playlist with the app identifier switched on: guide, archive and the plot of a title load. 2. A second shown playlist with the other choice: its guide loads too. 3. Set a reminder, stay in the app until it is due: the card comes once. Set another, leave the app just before: the notification comes within about a minute.
- Status: JVM `ProviderUaLogicTest`, `ExpiryMarkLogicTest`, `ReminderAlarmLogicTest`; **not device tested**.

### docs/TESTING.md
| T480 | Guide, identifier, reminders (T-600): `ProviderUaLogicTest` (identifier per playlist, unknown address unchanged, one repeat after a refusal), `ExpiryMarkLogicTest`, `ReminderAlarmLogicTest`. Device steps: B-880 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no website page is affected.

### docs/tasks/WORK_STATE.md
- T-600 (guide identifier, reminders) done on `audit/night-2026-12-24-t600`; not device tested. S8-30 left open, S8-22 needs no change.
