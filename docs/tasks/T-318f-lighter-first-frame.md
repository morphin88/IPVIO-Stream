# T-318f - Lighter first frame

**Status:** done in code (16 Dec 2026), **not device tested**. Chain 3 row 6; plan: `docs/tasks/T-318-fast-smooth-start.md` (section T-318f) and `docs/tasks/CHAIN-fast-start.md`. Approved by the maintainer (16 Dec 2026).

## Goal
Start work that the first frame does not read leaves the first composition (`AppContent`, `remember { ... }` on the main thread) and runs right after it. State objects are still created on the main thread; only the moment changes.

## Files
- `LateInitLogic.kt` (new): `ready`, `liveSyncMayStart`, `line` (pure rules, no Android imports).
- `MainActivity.kt`: `AppContent` - `Reminders.init/schedule`, `AudioLevel.init` and `LiveSync.start` moved out of the first `remember` into one `LaunchedEffect(Unit)`.
- Tests: `LateInitLogicTest.kt` (new, 5). Register B-333, TESTING T160, CHANGELOG.

## Decisions (with reasons, every caller checked)
| Init | Decision | Reason |
|---|---|---|
| `Reminders.init` + `schedule` (AlarmManager call) | **moved** | Readers: bell list in the header (`Reminders.list` is a Compose state list: the bell updates when it is filled), settings, TV guide, `Reminders.pending` card (empty before init, so nothing is missed; it runs again every check). `toggle` and `setLead` call `init` themselves. The alarm itself is stored in the system; a later `schedule` loses nothing. |
| `AudioLevel.init` | **moved** | `SoftAudio.factory` calls it again at every player start, so the player never sees an uninitialised value. Settings read `mode` (Compose state, updates). |
| `LiveSync.start` | **moved**, and only while the app is in front | It polls the network at once and registers preference listeners. `start` ends in `onForeground`; started late while the activity is stopped it would poll in the background, so the effect waits until `Reminders.foreground` (set in `onStart`) is true. Changes made before it starts are not tracked by the listeners; the first pull compares with the stored state as before (the start was never earlier than the first composition). |
| `PlayerSync.init` | **stays** | A player started from a reminder notification (`AppNav.openChannel`) can be created within the first seconds and reads the audio delay when it is wrapped; there is no later init on that path. One small preference read. |
| `DeadLinks.init` | **stays** | The first frame reads it: warning badges on cards (`HomeParts`, `Components`), and `PlaylistStore` filters (`filterVer`, `DeadLinks.hide`) when Home builds its rows. |
| `loadWishboxTexts` | **stays** | It registers translation blocks; a lookup before it returns the German key. Cheap (lazy parse, see A5). |
| `WatchStore`, `History`, `Library`, `QualityStore`, `PrivateCats`, `AppSettings`, `ChannelLists`, `PlaybackPrefs` | **stay** | Home reads them (continue watching, favourites, private categories). |
| `onCreate` inits (A2) | **not touched** | Each is small, sum unmeasured, and the plan asks for the low-risk part only. Revisit with the T-318a start line "Start: onCreate N ms". |

**When it runs:** after the first drawn frame, and when Home showed its rows (`StartGate.homeShown`) or after 4 s, whichever comes first (no playlist: Home never reports). Reason: the work is small, but it should not sit next to the first composition on a 1 GB box; 4 s cap so a slow load does not delay reminders for long.

**Data:** none. No key, file or format changed; same stores read later.

## Acceptance
- Cold start, Home, reminders and live sync as before (B-333 steps). JVM tests green. behaviour-check 0 missing. CI green.
- Diagnostics shows one line "Start: late init after N ms, took N ms".

## Risks
- The bell badge may appear a moment later than before (list filled after the first frame).
- A settings page opened within the first seconds shows the audio level mode / reminder list a moment later (Compose state updates it).
- Gain **not measured**; compare "Start: onCreate ... first frame ..." (T-318a) and the new line before and after.

## Test results
- `LateInitLogicTest` 5/5 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle). `MainActivity.kt` compiled by CI only. Device: not run.
