# T-263: Calm root composition (R2)

- **Status:** done in code; CI result in the final report; not device tested
- **Depends on:** T-262 (to measure).

## Goal
`App()` in `MainActivity.kt` reads `PlaylistStore.channels` directly (around lines 344 and 407), so every list change recomposes the whole tree. Read it where it is needed, or use a signature / `derivedStateOf` that changes only on real changes (reference: `liveViewSignature`). Check the same pattern for `PlaylistStore.loading`, `phase` and `merged` at the root and in `HomeScreen`. Behaviour unchanged.

## Acceptance criteria
- No root-level read of the full channel list where a narrower read suffices.
- Signature logic (if any) in a `*Logic.kt` with a JVM test.

## Risks
Missed recomposition: a screen not updating after a playlist refresh.

## Constraints (whole series)

- Maintainer approval 2026-12-13 covers T-262 to T-270, including the player core (`PlayerScreen.kt`, `PlayerLive.kt`, `Mem.kt`, `PlayerTuningLogic.kt`, `Playback.kt`).
- Not approved: visible design changes, new or upgraded dependencies, storage format / SharedPreferences / cache / backup changes, workflow, signing and version changes.
- One commit per task on branch `claude/vesper-refactor`. Green `testDebugUnitTest assembleDebug` before the next task. After 3 failed attempts or unclear risk to user data or playback: revert, write the reason here, continue with the next task.
- Reference: VesperTV (GPL-3.0-only, same licence family as IPVIO, GPL-3.0). A file ported close to verbatim keeps a KDoc line with its origin and licence (GPL requirement).

## What was done
- Cause confirmed in the code: `AppContent` (the root) read `PlaylistStore.channels` while composing (`searchList`, `all`, `liveAll`, effect keys, `all.isNotEmpty()` in the `when`) and `PlaylistStore.loading` (`traktReady`, `KeepScreenOn`). Every new list object recomposed the root and with it every child whose parameters were not equal. The `channels` getter also reads the filter versions (parental control, hidden titles, ignored groups) and a refilter tick, so those changes did the same.
- `PlaylistStore.phase` and `PlaylistStore.merged` are **not** read at the root or in `HomeScreen` (`phase` only in `LoadingOverlay.kt`; `merged` only inside `PlaylistStore`). Nothing to change there.
- `MainActivity.kt`:
  - `LaunchedOnList(key) { list -> ... }`: replaces `LaunchedEffect(list)`. The list is read in a `snapshotFlow` (with `distinctUntilChanged`, the same `==` comparison the effect key used), each emission cancels the previous run (`collectLatest` + `coroutineScope`), so the jobs run again after a list change exactly as before. Used for: search index, genre detection, language versions, private categories, screen caches and source index, sport alerts' live list (was a `SideEffect`), reminder tap, phone play request, remote navigation (colour keys). The latest lambda is used (`rememberUpdatedState`).
  - `WithChannels { all, live -> ... }`: reads the list in its own scope for the player, person, detail, browse and Boomer branches. A list change recomposes only that branch.
  - `hasChannels` and `traktReady`: `derivedStateOf` booleans, so the root recomposes only when they flip.
  - `PlaylistKeepAwake()`: the `KeepScreenOn("playlist", loading)` call in its own scope.
  - `start()`, `openEpg()`, the reminder card and the start-channel effect read the list when they run (`PlaylistStore.channels`, `liveNow()`), not through a root value.
- `HomeScreen.kt`: in the two `when` conditions that read `PlaylistStore.loading` first, `all.isEmpty()` is now tested first, so `loading` is read only when the list is empty (the only case where it matters). Same result.
- `RootListLogic.kt` (pure): `IdentityMemo`, the live channels per list object (replaces `remember(all)`). Test `RootListLogicTest`.
- Not changed: `HomeScreen` still reads the list where it shows it. No visible change, no storage change, no dependency.

## Test results
- `RootListLogicTest` 5/5 run locally (bundled Kotlin 2.0.21 compiler + JUnit 4.13.2).
- Parse-level check of `MainActivity.kt` and `HomeScreen.kt` with the same compiler: no syntax error (type errors only, because the Android classes are not on the classpath, so the change is **not type-checked** here).
- behaviour-check 775 markers, 0 missing. english-check, protected-check, ui-check: clean (ui-check reports two entries below baseline, not from this change).
- Gradle, CI and device: see the final report / `docs/tasks/WORK_STATE.md`.

## Device test steps (Fire TV / Android TV)
See B-277 in `docs/BEHAVIOUR-REGISTER.md` (refresh, hide / unhide, profile switch, search, phone play, colour key, player while refreshing, "Frames:" lines).

## Notes for the next tasks
- T-264 (group index): `HomeScreen` still reads `PlaylistStore.channels` at its top (`allRaw`) and recomputes everything keyed on it; that is where a per-group index would go. The root no longer interferes.
- T-265 (held keys): nothing needed from this task.
- T-266 (stable keys): `AppContent` builds `states = listOf(rememberLazyListState() ...)` as a new list on every composition, so `HomeScreen` is re-entered whenever the root recomposes for another reason (tab, back stack). A remembered list would stop that (TECH-DEBT 22).
- Risk to watch on device: a screen that does not update after a refresh would show as a stale list after step 1 or 4 of B-277. All list readers were moved, not removed; the one structural difference is that the effects now start from a snapshot flow instead of a composition key (first run is at the same point, right after the first composition).
