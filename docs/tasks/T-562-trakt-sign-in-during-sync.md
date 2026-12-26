# T-562 Trakt: sign-in read off the main thread, offline is no refusal, "Disconnect Trakt" stays

Findings S3-17, S3-18, S3-27 (`docs/audit/stage-3-stored-data.md`).

## Goal
The automatic Trakt sync does not decrypt on the main thread. Without network the app does not ask for a new sign-in. "Disconnect Trakt" during
a running sync stays.

## Cause (from the code, not reproduced on a device)
- S3-17: `autoSync` runs on the main thread and called `isConnected`, which decrypts the sign-in with the keystore, only to see whether there
  is one. `disconnect` decrypted there too.
- S3-18: when the access had run out, every failed renewal before the first request was reported as "Trakt refused the sign-in", also a
  missing network. At the second place every HTTP 4xx counted as a refusal, 408 and 429 included.
- S3-27: a running sync never looked again whether the sign-in was still there. It wrote the Trakt categories, the time and the summary after
  a disconnect, and a renewal stored the sign-in again.

## Change
- `autoSync` only checks that something is stored; the worker decrypts it. `disconnect` decrypts in the worker, for the request to Trakt.
- Only HTTP 400 and 401 to a renewal are a refusal. Everything else shows the existing text "not reachable".
- A sync remembers the stored (encrypted) text it started with; every save gives another text. A renewal is stored only while that text is
  still there, checked and written under one lock with sign-in and sign-out. The results are checked and written in one go on the main
  thread, where "Disconnect Trakt" runs.
- When the sign-in was removed or replaced during a sync, nothing is written. A new sign-in made meanwhile is synced right after. An access
  Trakt had just renewed for a removed sign-in is ended at Trakt, like the one "Disconnect Trakt" ends.

Not changed: sign-in flow, stored keys, encryption and format of the sign-in, texts, screens.

## Affected files
`TraktSync.kt`, `TraktAuth.kt`, `TraktSignInLogic.kt` (new), test `TraktSignInLogicTest.kt` (new).

## Acceptance criteria
Steps of B-842 pass.

## Risks
- A stored sign-in that cannot be decrypted now starts the worker once per app start. It ends there without a request.
- A renewal that cannot be encrypted (keystore gone) shows "not reachable" once instead of "refused". Trakt refuses the old
  sign-in at the next sync, which then shows "refused".
- HTTP 403 and other 4xx answers no longer ask for a new sign-in.
- The time and the summary of the last sync are now set on the main thread (`apply()`, in the same block as the categories before).

## Not done
- `ListImportUi.kt:66` (page "Import & Trakt") still calls `isConnected` while drawing: when the page opens and when a sync starts or
  ends. The file is not part of this task. The page must know whether the sign-in is readable, otherwise "Connect Trakt" would be
  missing for an unreadable one, so it needs a value loaded in the background.
- `signOut` still writes with `commit()` on the main thread, as before.

## Test results
- Counter-check: with the old rules put back into `TraktSignInLogic` (no comparison before the write, no answer and every 4xx are a
  refusal) 7 of the 8 new tests fail; with the change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,091 tests (8 new), 0 failed, 2 skipped; debug build ok. After that only
  the number of repeats in one new test was lowered (2,000 to 200, 9 s to 0.3 s) and the Trakt tests were run again: passed.
- behaviour-check (1,930 markers, 0 missing; the four new ones checked by hand), protected-check, ui-check, focus-check,
  untranslated-check and english-check clean.
- Not run: device, a real Trakt account, a real disconnect during a sync. No JVM test covers `TraktSync` and `TraktAuth` themselves.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- Trakt: without network the app no longer says that Trakt refused the sign-in. It asks for a new sign-in only when Trakt really refuses it (T-562, B-842). Not device tested.
- Trakt: "Disconnect Trakt" during a running sync now stays. Before, the sync could bring the Trakt categories and the sign-in back (T-562, B-842). Not device tested.
- Trakt: the automatic sync after the start no longer decrypts the sign-in on the main thread (T-562, B-842). Not measured on a device.

### docs/BEHAVIOUR-REGISTER.md
### B-842 Trakt: offline is no refused sign-in, "Disconnect Trakt" during a sync stays (T-562)

- Expected: the automatic sync after the start only checks on the main thread whether a sign-in is stored; it is decrypted in the background. When the access has run out and Trakt cannot be reached or is busy, the panel says that Trakt is not reachable and the sign-in stays. Only an answer 400 or 401 to the renewal asks for a new sign-in. "Disconnect Trakt" while a sync runs: no Trakt category, no time of the last sync and no sign-in come back. A new sign-in made while the old sync still runs is synced right after it.
- Marker: `if (running || TraktAuth.stored(app) == null) return` in `app/src/main/java/com/ipvio/stream/TraktSync.kt`
- Marker: `if (TraktAuth.stored(c) != signIn) return@withContext false` in `app/src/main/java/com/ipvio/stream/TraktSync.kt`
- Marker: `slot.replace(expected, { p.getString(KEY, null) })` in `app/src/main/java/com/ipvio/stream/TraktAuth.kt`
- Marker: `fun isRefusal(code: Int): Boolean = code == 400 || code == 401` in `app/src/main/java/com/ipvio/stream/TraktSignInLogic.kt`
- Test steps (**not device tested**): 1. Connected to Trakt, Settings > Import & Trakt > "Sync now": categories, check marks and the summary as before. 2. Set the date of the device a year ahead (the access counts as run out), network off, "Sync now": "Trakt cannot be reached right now", still connected. Set the date back, network on, "Sync now": works. 3. "Sync now" and at once "Disconnect Trakt": wait a minute, open Movies and Series: no Trakt category; restart the app: still not connected. 4. Connect again: the sync runs by itself. 5. Automatic sync "At every start": restart and wait about 20 seconds: the time of the last sync is new.

### docs/TESTING.md
| T442 | Trakt sign-in during a sync (T-562): `TraktSignInLogicTest` (8: no answer is no refusal, only 400 and 401 are, a removed or replaced sign-in is neither, a renewal replaces only the sign-in it started with and never brings back a removed one or overwrites a new one, two renewals in a row, removal and renewal at the same moment 200 times). `TraktSync` and `TraktAuth` themselves: device only, steps in B-842 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-562 (B-842, TESTING T442): Trakt sign-in decrypted in the background for the automatic sync, offline is no refusal, "Disconnect Trakt" during a sync stays. Open: device test; the page "Import & Trakt" still decrypts while drawing (`ListImportUi.kt`).

## Status
Done in code, not device tested.
