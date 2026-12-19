# T-222 – Player optimisation

## Goal

Smoother playback (less work on the main thread while a title plays, fewer needless writes, smaller buffers for the extra
players on low-RAM boxes), more error tolerance (no stray reconnects after a channel change), and playback settings the
viewer can tune. Three phases: phases 1 and 2 in this task's first pull request, phase 3 (splitting `PlayerScreen.kt`)
in a second pull request stacked on it.

The maintainer approved all three phases in advance (scheduled run of 10 Dec 2026, 19:00), including the protected player
files (`CLAUDE.md` sections 5 and 6). Open points were decided by the assistant under this rule: when unsure, keep the
current behaviour and user data, and record the decision (section "Decisions").

Branch: `claude/player-optimisation` (from `dev` at `2670a05`).

## Analysis (step 1)

Line numbers refer to `dev` at `2670a05`, before this task's changes. Paths are under `app/src/main/java/com/ipvio/stream/`.

### Buffers

- `Mem.kt:46-53` `bufferPlan(tier)`: tier 0 (< 1.5 GB or low-RAM flag) 10/25 s, start 1.0 s, rebuffer 5 s, 14 MB; tier 1
  20/40 s, 1.25 s, 6 s, 28 MB; tier 2 30/60 s, 1.5 s, 8 s, no own byte limit. `Mem.kt:55-61` `loadControl` scales the plan
  with `BufferLogic.level(bufferMode, bufferLearned)` and raises the byte limit with the heap (`BufferLogic.byteLimit`,
  12 % of the heap, at most 64 MB). Sound; no change.
- `Round17Logic.kt:156-202` `BufferLogic`: automatic mode learns one level per stutter burst (`learnBuffer`) and relaxes
  after 5 clean playbacks of 2 minutes. Sound; no change. Covered by `PlayerBufferTest`, `BufferRelaxTest`.
- `LivePreview.kt:91-94`: home preview player with fixed 2.5/8 s, start 1 s, rebuffer 1.5 s, **6 MB** on every device.
- `DualView.kt:65-68`: second picture / multi view with fixed 3-4/12-15 s; the small tile has 4 MB, the **PiP or split
  picture has no byte limit** (Media3's default target is sized for the main player). On a tier-0 box the second picture's
  buffer comes on top of the main player's 14 MB.

### Data source chain

- `PlayerScreen.kt:156-178`: `DefaultHttpDataSource` with cross-protocol redirects, 10 s connect, 15 s read →
  `DefaultDataSource` → `HostFailover.DataSourceWrapper` (backup servers of a login) → `DownloadStore.playbackFactory`
  (`DownloadStore.kt:384-392`, finished downloads and cached segments are read locally, one cache lookup per open) →
  `TapAwareDataSource` (`LiveTimeshift.kt`, `tap://` for the device buffer) → `NonIdrHlsMediaSourceFactory` with
  `IptvLoadErrorPolicy`. No stutter cause found: the per-open cache lookup is a map/index read. No change.

### Errors and retries

- `PlayerNet.kt` `IptvLoadErrorPolicy`: 6 load retries inside Media3 (growing pause up to 5 s), no retry for final HTTP
  4xx and certificate mismatches. No change.
- `PlayerScreen.kt:761-783` `onPlayerError`: up to **3** retries for movies and episodes, **50** for live, then dead-link
  mark, source switch (`switchSource`, movies and episodes only) or the error text. Limits are fixed; the texts show
  "(n/3)".
- `PlayerScreen.kt:705-726` watchdog tick (every 5 s): buffering longer than `LiveRecoverLogic.stallMs` (10 s live, 30 s
  movies) reconnects; live without limit, movies **2** times. Because the start of buffering is only seen on a tick, the
  real timeout is 10-15 s (live) or 30-35 s. Kept (decision D5).
- **Finding F5 (error tolerance):** the retry of `onPlayerError` (`PlayerScreen.kt:779`, up to 10 s later) and the
  reconnect after a server-ended live stream (`PlayerScreen.kt:821`, 0.8 s later) are posted to the handler without a
  check that the same stream is still playing. Zapping in that window runs `LiveTimeshift.reconnect` on the new channel: with
  the device buffer it kicks the new channel's connection (`LiveTimeshift.kt:251`), so the new channel stalls once right
  after the zap; without the buffer it jumps to the live edge. For movies `prepare()` is a no-op when the new title is not
  in error.
- `LiveRecoverLogic.kt`: quiet live retries, growing pause up to 10 s, 30 server-ended streams in a row. No change.

### Live

- `LiveTimeshift.kt:248-256` `reconnect`: kicks the tap or re-prepares at the live edge. No change.
- Stutter (`PlayerScreen.kt:796-811`): `StallLogic` counts rebuffering in the middle of playback; too many raise the
  automatic buffer and switch the source for movies and episodes. **Live channels only clear the counter**, even when the
  same channel exists in other qualities (`liveAlts`, `PlayerScreen.kt:425-442`).

### Recomposition

- `PlayerScreen.kt:228-230, 981-992`: `pos`, `dur`, `buffered` are written every 500 ms (movies and episodes only). The
  screen already reads them through lambdas (`posNow`, `durNow`, `bufNow`, `segsNow`) and `derivedStateOf`
  (`hasDur`, `activeSeg`, `showNextCard`): the seek bar, mini dock, overlays, end time and next pill read them only in
  their own scopes. No further change needed.
- **Finding F2:** `behindSec` (`PlayerScreen.kt:1099-1108`, written every second while live) is read directly in the
  control bar: `PLiveChip(behindSec = behindSec)` (`PlayerScreen.kt:1511`). The nearest restart scope is the content of the
  control bar's `AnimatedVisibility`, so every change recomposes the whole live control bar (info block, recent channels,
  button row). For HLS channels the live offset (`player.currentLiveOffset`) is usually above 3 s and moves by a second at
  a time, so while the bar is open it recomposes about once a second.

### Progress saving

- `PlayerScreen.kt:576-600` `saveProgress()` runs from the 5-second tick (`PlayerScreen.kt:712`), on pause, on background
  release, before the next episode and on dispose.
- `Store.kt:651-672` `WatchStore.save`: changes the snapshot list `entries`, builds the JSON of up to 30 entries and writes
  `ipvio_watch` with `apply()` – **also while paused**, because the time stamp `now` changes on every call.
- `Store.kt:731-743` `EpProgress.put`: writes only when the second value changes (so not while paused); `store` copies the
  preferences map once to check the 400-series limit. Cost per call is small; no change.
- **Finding F1:** while the player is paused or stuck at the same position, the tick still rewrites `ipvio_watch` every
  5 s (JSON plus a queued disk write; Android waits for queued writes when the activity stops).

### Live still captures

- `PlayerScreen.kt:970-979`, `LiveStills.kt:61-72`, `LiveStillLogic.kt:17-18`: first still after 15 s, then every 2
  minutes, 320×180 via `PixelCopy`, JPEG compression on a background scope. Cost is negligible. No change (F4).

### Preview players

- **Finding F3:** see Buffers. `LivePreview` and `SecondStream` ignore the RAM tier.

### Playback settings (existing)

| Setting | Where defined | Storage (file, key) | Default |
| --- | --- | --- | --- |
| Quality with several sources | `Playback.kt:74` `PlaybackPrefs.quality` | `ipvio_playback`, `quality` | Automatic (0) |
| Switch source on trouble | `Playback.kt:77` `PlaybackPrefs.autoFallback` | `ipvio_playback`, `fallback` | on |
| Technical info on the detail page | `Playback.kt:80` `PlaybackPrefs.probe` | `ipvio_playback`, `probe` | on |
| Tunneled playback (Live TV) | `Playback.kt:83` `PlaybackPrefs.tunneling` | `ipvio_playback`, `tunneling` | off |
| Learned 4K limit | `Playback.kt:86-88` | `ipvio_playback`, `learned_cap`, `fails_4k` | 0 |
| Buffer mode | `Store.kt:89` `AppSettings.bufferMode` | `ipvio_general`, `buf_mode` | Automatic (0) |
| Learned buffer level | `Store.kt:90` | `ipvio_general`, `buf_learned`, `buf_clean` | 0 |
| Frame rate matching | `AppSettings.autoFps` | `ipvio_general` | (unchanged) |
| Seek step, hide time, auto next, skip intro/outro, end time, clock | `AppSettings` | `ipvio_general` | (unchanged) |
| Second picture layout | `DualPrefs` | (unchanged) | (unchanged) |

UI: Settings > Player, tabs "Playback", "Intro and next episode", "Clock in picture", "Network and frame rate" (buffer,
frame rate), "Second picture", "Source & quality" (`SettingsHub.kt:873-980`, `SettingsExtra.kt:54-82`).

### Structure of `PlayerScreen.kt` (for phase 3)

Top-level declarations: `PlayReq` (98, public, used across the app), `digitOf` (110), `STALKER_NO_ADDRESS` (117),
`SLEEP_MIN` (119), `Panel` (121), `Flash` (123), `MenuEntry` (125), `SPEEDS` (127), `ASPECTS` (128), `STEP_OPTIONS` (129),
`applyStyle` (131), `findActivity` (146), `PlayerScreen` (150-2052), `ScrubCard` (2055), `MiniSeekDock` (2077), `NextPill`
(2096), `openStream` (2107, internal, used by `LivePreview`, `DualView`, `LiveTimeshift`).

Inside `PlayerScreen`: player construction (156-180); about 90 `remember` states (183-305); local functions for seeking,
zapping, panels, sources, tracks, progress, archive (338-700); the listener and tick `DisposableEffect` (705-866);
lifecycle and network effects (868-925); stream opening and timers (937-1124); the root `Box` with the key handler
(1126-1245), video (1246-1335), messages (1336-1443), skip and next (1444-1460), control bar (1461-1743), channel list and
guide (1745-1767), menus (1769-2050).

Shared state: almost every block reads `player`, `cur`, `controls`, `panel` and writes several of the ~90 states. Self
contained: the top-level helpers, the three private composables at the end, and the menu panels SUBSTYLE, CLOCK, ENDOV,
SUBDELAY, AVDELAY, STEP, SPEED, SLEEP, ASPECT (they read `AppSettings`, `ctx`, `panelFocus`, `back`, `panelParent` and one
or two local states).

## Findings by priority and fix

| ID | Priority | Finding | Fix | Phase |
| --- | --- | --- | --- | --- |
| F5 | high | Delayed retry or live reconnect hits the next channel after a zap | Posted retries carry the stream they were made for and do nothing when `cur.url` changed | 1 |
| F2 | medium | `behindSec` recomposes the whole live control bar about once a second | Read it inside a small composable through a lambda | 1 |
| F1 | medium | Progress tick rewrites `ipvio_watch` every 5 s while paused | The tick skips the save when stream, position and duration did not change since the last save | 1 |
| F3 | medium | Preview and second-picture buffers ignore the RAM tier | Byte limits from a pure rule: tier 0 home preview 4 MB (was 6), PiP/split 6 MB (was none); tiers 1 and 2 unchanged | 1 |
| F6 | medium | Retry limits are fixed (3 movies, 50 live, watchdog 2) | New setting "Automatic retries": fewer, normal (today's values, default), more | 2 |
| F7 | medium | A live channel that stutters never moves to another quality of the same channel | New setting "Live TV: other quality on stutter" (off by default, needs "Switch source on trouble") | 2 |
| F8 | low | The home live preview can only be turned off with "Weak device" | New setting "Live preview on the home screen" (on by default) | 2 |
| F4 | none | Live still capture every 2 minutes | No change: cost negligible | – |
| F9 | none | Watchdog timeout is 10-15 s instead of 10 s | No change (D5) | – |

## Phases

### Phase 1 (this pull request): low-risk fixes, no visible change on most devices

1. F5 – guard the posted retries (`PlayerScreen.kt`).
2. F2 – `LiveChipSlot` reads `behindSec` through a lambda (`PlayerScreen.kt`).
3. F1 – `ProgressSaveLogic.tickSaveNeeded` and `saveProgress(fromTick = true)` in the tick (`PlayerTuningLogic.kt`,
   `PlayerScreen.kt`).
4. F3 – `PreviewBufferLogic` and its use in `LivePreview.kt` and `DualView.kt` with `Mem.tier(ctx)`.

### Phase 2 (this pull request): settings

1. `PlaybackPrefs.retryLevel` (`retry_level`), used for the error retries and the movie watchdog through
   `PlaybackTuningLogic`.
2. `PlaybackPrefs.liveFallback` (`live_fallback`): `switchSource` also works for live channels with other qualities when
   this and `autoFallback` are on; called on live stutter.
3. `PlaybackPrefs.homePreview` (`home_preview`): gates the home live preview.
4. UI rows, translations (`DictT222.kt`), settings reset, register entries, docs.

### Phase 3 (next session, second pull request): split `PlayerScreen.kt` as a pure move

Rules: move only; same package; `private` becomes `internal` only where the moved code is called from another file; one
commit per step; verify by grep and normalised diff after each step. Check before each step that no other declaration in
the package has the same name (`grep -rn "class Panel\b\|enum class Panel\b"` etc.); if one exists, leave the declaration
in place and record it.

| Step | Target file | What moves | Why |
| --- | --- | --- | --- |
| 3.1 | `PlayerScreenTypes.kt` | `digitOf`, `STALKER_NO_ADDRESS`, `SLEEP_MIN`, `Panel`, `Flash`, `MenuEntry`, `SPEEDS`, `ASPECTS`, `STEP_OPTIONS` (private → internal) | Constants and small types without state |
| 3.2 | `PlayerViewSetup.kt` | `applyStyle`, `findActivity` (private → internal) | View helpers, no Compose state |
| 3.3 | `PlayerOverlays.kt` | `ScrubCard`, `MiniSeekDock`, `NextPill`, and `LiveChipSlot` from phase 1 (private → internal) | Self-contained composables with lambda parameters |
| 3.4 | `PlayerStream.kt` | `openStream` (stays internal) | Used by four files |
| 3.5 | `PlayerSettingsPanels.kt` | Extract the panels SUBSTYLE, CLOCK, ENDOV, SUBDELAY, AVDELAY, STEP into composables with parameters `ctx`, `back`, `leftBack`, `panelFocus`, `onClose` | They read only settings objects and these values |
| 3.6 | `PlayerSettingsPanels.kt` | SPEED, SLEEP, ASPECT panels, with their state as value plus callback | Only if every read value can be a parameter of the same type |
| – | stays | `PlayReq` | Public type used across the app; moving it gains nothing and touches many readers' mental map |
| – | stays | Player construction, states, local functions, listener and tick effect, lifecycle and network effects, key handler, video block, control bar, channel list, MENU, QUALITY, TRACKS, ARCHIVE, EPISODES panels | They read and write many of the ~90 local states; extracting them would need large parameter lists or a state holder (a rewrite, not a move) |

Order: 3.1 → 3.2 → 3.3 → 3.4 (top-level moves first), then 3.5 and 3.6 (extractions). Behaviour register markers that
point at moved code are updated in the same commit.

### Phase 3 result (branch `claude/player-split`, pull request https://github.com/Emrodev/IPVIO-Stream/pull/312, stacked on #311)

`PlayerScreen.kt`: 2,143 → 1,962 lines. One commit per step. Steps 3.2 to 3.5 can each be reverted on their own (a revert
may need a small manual merge in the import block of `PlayerScreen.kt`). Step 3.5 uses `STEP_OPTIONS` from 3.1, so 3.1 can
only be reverted after 3.5.

| Step | Commit | Result |
| --- | --- | --- |
| 3.1 | `eae8142` | Done. `PlayerScreenTypes.kt`: `digitOf`, `STALKER_NO_ADDRESS`, `SLEEP_MIN`, `Panel`, `Flash`, `MenuEntry`, `SPEEDS`, `ASPECTS`, `STEP_OPTIONS` (private → internal) |
| 3.2 | `1c67660` | Done. `PlayerViewSetup.kt`: `applyStyle`, `findActivity` (private → internal); four imports no longer used in `PlayerScreen.kt` removed |
| 3.3 | `f98373a` | Done in part. `PlayerOverlays.kt`: `LiveChipSlot`, `MiniSeekDock`, `NextPill` (private → internal); `BoxScope` import removed from `PlayerScreen.kt` |
| 3.4 | `043e0cb` | Done. `PlayerStream.kt`: `openStream` (already internal); `MediaItem` import removed from `PlayerScreen.kt` |
| 3.5 | `a6facb0` | Done. `PlayerSettingsPanels.kt`: the panels SUBSTYLE, CLOCK, ENDOV, SUBDELAY, AVDELAY, STEP as `BoxScope.SubStylePanel`, `ClockPanel`, `EndTimePanel`, `SubDelayPanel`, `AvDelayPanel`, `SeekStepPanel` with the parameters `ctx` (not for SUBDELAY, which does not read it), `back`, `leftBack`, `panelFocus`, `onClose` |
| 3.6 | – | Not done (see below) |

Left in `PlayerScreen.kt`:

- `ScrubCard`: left in PlayerScreen.kt, reason: it has two raw colours (`Color(0x...)`); in a new file `ui-check.sh` reports
  them as new (a new file's baseline is 0), and the baseline may only be lowered. Replacing them with tokens would be a
  visible change, not a move.
- SPEED, SLEEP, ASPECT panels (step 3.6): left in PlayerScreen.kt, reason: each one writes local state of `PlayerScreen`
  (`speedIdx` and the player speed; `sleepIdx` and `sleepAt`; `aspect` and `flash`, reading `videoAr`). As composables they
  would keep only the `PSimplePanel`/`PChoiceList` call (two or three lines) while their logic stays in `PlayerScreen.kt` as
  callbacks, and the state reads would move to the caller. No gain for the risk.
- `PlayReq` and everything listed as "stays" in the plan above (shared local state).

Decisions:

- `applyStyle` (3.2) has a namesake: the member `AppSettings.applyStyle(c: Context, style: Int)` in `Store.kt` (T-212). It is
  a member of an object with another parameter list, and its only caller (`SettingsHub.kt`) calls it qualified, so the
  top-level `internal fun applyStyle(v: PlayerView)` cannot be confused with it. Moved; recorded here because the plan asks
  to check names.
- The extracted panels read only Compose snapshot state besides their parameters (`AppSettings.sub*`, `clock*`,
  `endOverlay*`, `seekStep`, `PlayerSync.subMs`, `avMs`, all `mutableStateOf`/`mutableIntStateOf`), so they redraw when a
  value changes even when the Compose compiler (Kotlin 2.2.10, strong skipping) skips them on a recomposition of
  `PlayerScreen`.
- KDoc lines were added to the six new composables (one line each). No other text was added to code.
- Behaviour register: no marker pointed at moved code (B-223 marks the call `if (cur.live) LiveChipSlot { behindSec }`,
  which stays in `PlayerScreen.kt`), so no marker changed.

Verification after each step (scripts in the session scratchpad, results below):

| Check | 3.1 | 3.2 | 3.3 | 3.4 | 3.5 |
| --- | --- | --- | --- | --- | --- |
| Each moved declaration defined once in the package (grep) | 9/9 | 1/1 + `applyStyle` 2x (see decision) | 3/3 | 1/1 | 6/6 |
| Moved text identical to the original, apart from `private` → `internal` (normalised diff against `efa0498`) | yes | yes | yes | yes | bodies identical after a 12-space shift; `PSimplePanel` arguments identical apart from `onClose`/`leftBack` |
| No line lost or added (original `PlayerScreen.kt` = current one + new files, imports left out) | 0/0 | 0/0 | 0/0 | 0/0 | `PlayerScreen.kt` identical outside the six branches |
| Uses of each moved name before = after, declaration not private (grep) | yes | yes | yes | yes (7 uses in 4 files) | one call per panel |
| Imports: every imported name used in the new file is imported; removed imports have no use left (grep) | yes | yes | yes | yes | yes |
| kotlinc 2.0.21, whole package without the Android classpath: diagnostics compared with `efa0498` (import lines left out) | identical | identical | identical | identical | differs only by unresolved Android/Compose types in the new signatures (`BoxScope`, `Context`, `FocusRequester`, `Composable`) and the new names at their calls (their `BoxScope` receiver cannot resolve without Compose); no local of `PlayerScreen` unresolved |

After all steps: the sorted list of all string literals in `app/src/main` is identical to `efa0498` (14,687 literals; the
check from `docs/REFACTORING-PROGRESS.md`); the sequence of `remember`, `LaunchedEffect`, `DisposableEffect`,
`derivedStateOf`, `produceState` and `snapshotFlow` lines in `PlayerScreen.kt` is unchanged (178 lines), and the new files
have none.

## Settings (phase 2)

| Setting (English label) | German key | Storage | Values | Default | Where |
| --- | --- | --- | --- | --- | --- |
| Automatic retries | `Automatische Neuversuche` | `ipvio_playback`, `retry_level` (int) | 0 fewer (movies 1, live 20, watchdog 1), 1 normal (3, 50, 2), 2 more (6, 100, 4) | 1 = today's values | Settings > Player > "Network and frame rate", below the buffer |
| Live preview on the home screen | `Live-Vorschau auf der Startseite` | `ipvio_playback`, `home_preview` (bool) | on, off | on = today | same tab |
| Live TV: other quality on stutter | `Live TV: bei Ruckeln andere Qualität` | `ipvio_playback`, `live_fallback` (bool) | on, off | off = today (reconnect only) | Settings > Player > "Source & quality", below "Switch source on trouble", shown when that is on |

The buffer mode keeps its key `buf_mode`, values and labels. `autoFallback` (`fallback`) is reused as the master switch for
switching sources, as asked; the live part needs its own key so that existing users (who have `fallback` on by default)
see no change. "Reset settings" for the player section also resets the three new values.

## Changes

| File | Reason |
| --- | --- |
| `PlayerTuningLogic.kt` (new) | Pure rules: `ProgressSaveLogic`, `PreviewBufferLogic`, `PlaybackTuningLogic` |
| `PlayerScreen.kt` | F5, F2, F1, retry limits from the setting, live source switch |
| `LivePreview.kt`, `DualView.kt` | F3 |
| `Playback.kt` | Three new `PlaybackPrefs` fields and setters |
| `HomeScreen.kt` | `liveOn` respects `PlaybackPrefs.homePreview` |
| `SettingsHub.kt`, `SettingsExtra.kt` | Setting rows |
| `SettingsReset.kt` | Reset the new values with the player section |
| `DictT222.kt` (new), `Lang.kt` | Translations, registration |
| `app/src/test/.../PlayerTuningLogicTest.kt` (with `PlaybackTuningLogicTest`), `DictT222Test.kt` (new) | JVM tests |
| `docs/BEHAVIOUR-REGISTER.md`, `docs/PLAYER.md` (new), `docs/SETTINGS.md`, `docs/TESTING.md`, `docs/tasks/TRANSLATION-QUEUE.md`, `CHANGELOG.md`, `docs/tasks/WORK_STATE.md` | Documentation |

## Not changed

- SharedPreferences names and existing keys (`ipvio_playback`, `ipvio_general`, `buf_mode`, `buf_learned`, `buf_clean`,
  `fallback`, `tunneling`, `ipvio_watch`, `ipvio_eprog`), the stored values and their format, backup JSON keys.
- Manifest components, phone-remote routes, existing German UI strings.
- `Mem.bufferPlan`, `BufferLogic`, `IptvLoadErrorPolicy`, `LiveRecoverLogic`, `LiveTimeshift`, `HostFailover`,
  `DownloadStore`.
- No dependency changes.

## Acceptance criteria

1. With default settings, movies, episodes and live channels retry exactly as before (3, 50, watchdog 2; same texts).
2. A retry or live reconnect planned for a stream does nothing once another stream plays.
3. While paused, `ipvio_watch` is no longer rewritten every 5 s; resume positions and their format are unchanged.
4. On tier 1 and 2 devices the preview and second-picture buffers are unchanged; on tier 0 they are capped (4 MB, 6 MB).
5. The live chip value changes without recomposing the rest of the control bar.
6. The three new settings exist with the defaults above, keep their value after a restart and are reset by "Reset
   settings" for the player.
7. Every new text exists in all 15 languages (`DictT222Test`).
8. `behaviour-check.sh`, `protected-check.sh`, `ui-check.sh`, `english-check.sh` show no new finding.

## Risks

- Nothing was compiled here: typos in Kotlin can break the build. Changes are kept small; the maintainer builds first.
- F1: if a stream's position stays the same while it plays (a stalled decoder), the tick does not refresh the time stamp;
  the explicit saves on pause, background and exit still do.
- F3: tier-0 boxes keep less of the second picture in memory; on a slow line the second picture may stutter earlier.
- F7 (opt-in): a live quality switch reopens the stream (short black picture), as choosing a quality by hand does.

## Decisions

- D1 Retry levels: three levels; "normal" equals today's limits so nobody notices the update. Alternative (a free number)
  rejected: harder to choose with a remote, no clear benefit.
- D2 Live source switch reuses `autoFallback` as master switch plus a new `live_fallback` key, default off. Alternative
  (extend `autoFallback` to live) rejected: it would change behaviour for every existing user.
- D3 "Preview buffer on or off" is implemented as the home live preview switch (the only preview that runs without the
  user asking for it). The guide preview already has its own switch (`LiveSettings.guidePreview`); the second picture is
  started by hand.
- D4 Progress saving while playing stays every 5 s: a longer interval would lose more of the resume point when the box is
  unplugged. Only unchanged saves are skipped.
- D5 Watchdog timing stays (stall seen on the 5-second tick). Measuring from the exact start of buffering would reconnect up
  to 5 s earlier; that is a behaviour change without a reported problem.
- D6 Live stills unchanged (F4).
- D7 `EpProgress.store` unchanged: the map copy for the 400-series check costs little, and changing when old series are
  forgotten would touch user data.
- D8 Buffer mode labels unchanged: they already describe the levels.
- D9 Translation file follows `DictT208.kt` exactly (main block of 9 languages, six column blocks: 15 languages). Ukrainian
  falls back to English like the T-208 texts.
- D11 Retry messages: the old keys end in "/3" and "/2" as fixed text, so "(1/6)" would not be translated. Two new keys with
  `{#0}/{#1}` were added; with "Normal" the shown text is the same as before.
- D12 A live quality switch starts at the live picture (`startMs = 0`) and does not count toward the learned 4K limit of
  movies (`note4kTrouble` only for non-live).
- D13 Settings search entries for the new rows were not added (optional, `SETTING_HITS`); the rows are on the tabs named
  in the hints.
- D14 (review follow-up) The live quality switch goes down only; the better quality comes back after a channel switch
  (`triedUrls` is cleared on zap). Going back up automatically after a stable period was rejected for now: the switch
  back interrupts the picture and can flip back and forth on a weak line. The hint of the setting now says so.
- D15 (review follow-up) PiP and split on tier 0 use `setPrioritizeTimeOverSizeThresholds(true)`
  (`PreviewBufferLogic.secondStreamTimeFirst`): 6 MB are about 2 s of a 25 Mbit/s stream, less than the 4 s minimum. At
  most the minimum is buffered beyond the limit, still far less than before (no limit). The main player keeps "size first"
  (`Mem.loadControl`): its 14 MB already hold several seconds, and its byte limit protects the main picture's memory.
  Multi view tiles keep their old setup.
- D10 Task ID T-222: the `/new-task` rule takes the highest ID in `docs/tasks/` and `WORK_STATE.md` (T-221, named as next
  free) plus one.

## Documentation

`docs/PLAYER.md` (new, describes the playback path), `docs/SETTINGS.md`, `docs/BEHAVIOUR-REGISTER.md` (B-220 to B-226),
`docs/TESTING.md` (T49, T50), `docs/PLAYER.md` created (it did not exist), `docs/tasks/TRANSLATION-QUEUE.md`, `CHANGELOG.md` (Unreleased), `docs/tasks/WORK_STATE.md`.

## Device test steps (maintainer)

Low-RAM box (1 GB, tier 0) and Fire TV stick:

1. Movie: play 2 minutes, pause 1 minute, press Back. "Continue watching" shows the paused position. Start again: resumes
   there.
2. Episode: same; the episode list shows the progress bar; let it end: next episode starts (auto next on).
3. Live: zap quickly through 10 channels with Up/Down, with "Live buffer" (rewind) on and off: every channel starts, no
   extra black picture or stall about 1-10 s after a zap.
4. Live HLS channel: open the control bar and leave it open for 30 s: the "LIVE −m:ss" chip counts; the buttons stay
   responsive (no lag when moving between them).
5. Pull the network cable (or turn off Wi-Fi) for 20 s during a movie and during a live channel: the messages appear as
   before ("(n/3)"), playback continues after the network is back.
6. Settings > Player > "Network and frame rate": "Automatic retries" shows "Normal". Choose "More", pull the network during
   a movie: the text counts to 6 ("(n/6)"). Choose "Fewer": one retry, then the source switch or the error text.
7. Same tab: turn "Live preview on the home screen" off: on Home, a Live TV card shows its still or logo only, no muted
   video. Turn it on again: the preview plays after 1.5 s.
8. Settings > Player > "Source & quality": with "Switch source on trouble" on, turn on "Live TV: other quality on stutter".
   Play a channel that exists in several qualities (the Quality button in the live bar shows them) on a weak line: after
   repeated stutter the notice "Stutters – switching to …" appears and the next quality plays. With the switch off, the
   channel only reconnects as before.
9. Low-RAM box: second picture (PiP and split) and the four-tile view run; memory in the Android Studio profiler stays
   below the values before the update.
10. Settings > "Reset settings" for the player: the three new settings go back to Normal / on / off.

## Test results

- Phase 1: `PlayerTuningLogicTest` 9/9 passed with kotlinc 2.0.21 and JUnit 4.13.2 (outside Gradle).
- Syntax check of `PlayerScreen.kt`, `LivePreview.kt`, `DualView.kt`, `PlayerTuningLogic.kt` with kotlinc 2.0.21 without the
  Android classpath: no syntax error (only unresolved Android and Compose references, expected without the SDK).
- Phase 1 scripts: `behaviour-check.sh` 523 markers, 0 missing; `protected-check.sh` nothing removed or renamed (it lists
  three preference names added on `dev` before this task, compared with `main`); `ui-check.sh` 0 entries over baseline (same
  as `dev`); `english-check.sh origin/dev` no German word in added lines.
- Phase 2: `PlayerTuningLogicTest` 9/9, `PlaybackTuningLogicTest` 6/6, `DictT222Test` 7/7 passed with kotlinc 2.0.21 and
  JUnit 4.13.2 (22 tests; `DictT222Test` compiled with a scratch stub of `I18nCore`, outside Gradle). A script check
  confirmed that every key of `DictT222` appears verbatim in `SettingsHub.kt`, `SettingsExtra.kt` or `PlayerScreen.kt`.
- Phase 2 scripts: `behaviour-check.sh` 533 markers, 0 missing; `protected-check.sh` nothing removed or renamed (same
  three `dev` preference names listed against `main`); `ui-check.sh` 0 entries over baseline (2 below baseline, already on
  `dev`; baseline not touched); `english-check.sh origin/dev` TEXT 0, COMMENT 0, MSG 0, UI 1, CODE 3, KEY 1: the five
  findings are the new German UI texts and retry messages, which are translation keys with rows in `DictT222.kt` (the
  script reports only; it cannot see that a `ToggleRow` or `msg` text is a key).
- `/ui-system`: the rows use only `SelectRow`, `ToggleRow` and `Hint` from `SettingsHub.kt` (DESIGN.md sections 2 and 3:
  tokens and focus come from these shared components); no new colour, radius or size.
- Phase 3: checks per step in "Phase 3 result". Scripts: `behaviour-check.sh` 533 markers, 0 missing; `protected-check.sh`
  (against `origin/main` and `origin/dev`) no change in protected identifiers; `ui-check.sh` 0 entries over baseline (2 below,
  already on `dev`); `english-check.sh efa0498` (phase 3 only) TEXT 0, COMMENT 0, UI 0, MSG 0, CODE 5, KEY 2: all seven are
  German UI texts that moved unchanged (translation keys).
- Gradle build, Android Lint, unit tests in Gradle: not run (no Android SDK here). The phase 3 split was not compiled.
- Device tests: not run.

## Status

Pull request for phases 1 and 2: https://github.com/Emrodev/IPVIO-Stream/pull/311.

Phase 1: done (B-220 to B-223; the live chip scope F2 got its own entry B-223). Phase 2: done (B-224 to B-226, TESTING T49 and T50, `DictT222`). Phase 3: done in part (3.1 to 3.5; 3.6 and `ScrubCard` left in place, reasons in the phase 3 result), branch `claude/player-split`, pull request into `dev` stacked on #311.

## Phase 3 prompt

Prompt for the phase 3 session (started automatically by the phase 1 and 2 session; it can also be started by hand with this text, on the branch `claude/player-optimisation`, Opus, effort "high"):

````text
You are working on the IPVIO Stream repository (Android TV player app, Kotlin, Jetpack Compose without material3, Media3/ExoPlayer). Repository: Emrodev/IPVIO-Stream. You run on Opus with effort "high"; do not start any further session.

Mission: implement phase 3 of the player optimisation without asking questions: split PlayerScreen.kt into smaller files as a pure move refactoring. Phases 1 and 2 are done on the branch claude/player-optimisation (pull request: https://github.com/Emrodev/IPVIO-Stream/pull/311). The task file with the analysis and the split plan is docs/tasks/T-222-player-optimisation.md. The maintainer has approved this phase in advance, including the protected file PlayerScreen.kt. Decide open points yourself under this rule: when unsure, leave the code where it is and record why in the task file. Do not stop to ask.

Setup
1. Read CLAUDE.md, docs/tasks/WORK_STATE.md, docs/tasks/T-222-player-optimisation.md (section on phase 3), docs/PLAYER.md and docs/BEHAVIOUR-REGISTER.md. Follow CLAUDE.md except where this prompt overrides it.
2. Create the branch claude/player-split from claude/player-optimisation. Push only there: git push -u origin claude/player-split. Never push to main, dev or claude/player-optimisation.

Hard constraints
- There is no Gradle, no Android SDK, no Kotlin compiler and no device here. Do not claim anything was built, passed or device-tested. Mark every such check as "not run".
- No dependency changes. No renaming of SharedPreferences keys, file names, backup JSON keys, phone-remote routes, manifest components or German UI strings.
- Everything in the repository is English. No secrets in commits.

Move rules
- Move code only. No logic change, no renaming, no reformatting, no signature change, no reordering of statements, no change to remember keys, LaunchedEffect or DisposableEffect keys, or the order of effects.
- New files stay in the package com.ipvio.stream, next to PlayerScreen.kt, with English names that match the content (follow the split plan in the task file).
- Move first: top-level private functions, classes and composables that do not capture local state of PlayerScreen. Change `private` to `internal` only where the moved code is called from another file; never make anything public.
- A block inside the PlayerScreen composable may be extracted into its own composable only if every value it reads is passed as a parameter with the same type, and every state it writes is passed as a callback or the existing state holder. If a block shares too much local state to extract safely, leave it in place and record it in the task file as "left in PlayerScreen.kt, reason: ...".
- Copy every import the moved code needs; remove an import from PlayerScreen.kt only if nothing there uses it any more (check with grep).
- One commit per moved group, with a message that names what moved where, so each step can be reverted on its own. Push after each step. End each commit message with the attribution lines from your system instructions.
- After each step verify by script and record the result in the task file:
  - every moved declaration is defined exactly once in the package (grep);
  - the moved text is identical to the original apart from the visibility keyword and extracted parameters (diff of the normalised text);
  - every call site still resolves to a declaration with the same name and parameter list (grep).
- Code markers in docs/BEHAVIOUR-REGISTER.md that point at PlayerScreen.kt are updated to the new file in the same commit. Do not delete any marker.

Checks and documentation
- Run .claude/scripts/behaviour-check.sh, .claude/scripts/protected-check.sh, .claude/scripts/ui-check.sh and .claude/scripts/english-check.sh (against dev). Report the exact output summary of each. Fix any failure caused by your change.
- Update docs/ARCHITECTURE.md and docs/PLAYER.md with the new file structure. Update the phase 3 section of the task file (done, left in place, reasons, verification results).
- Add a short entry to CHANGELOG.md under "Unreleased" (internal change, no visible effect). Update docs/tasks/WORK_STATE.md with a handoff entry at the top.

Pull request
- Base: dev. Head: claude/player-split. Title: "Split PlayerScreen.kt into smaller files (player optimisation phase 3)".
- Body: use .github/pull_request_template.md and keep every heading. Say that this pull request is stacked on https://github.com/Emrodev/IPVIO-Stream/pull/311 and must be merged after it; until then the diff also shows the phase 1 and 2 commits. List every phase 3 commit with what moved where, so a single step can be reverted if the build fails. Tests: no new unit tests unless added; Gradle, unit tests and device tests did not run; the split was not compiled. Manual test steps: build in Android Studio first, then a short smoke test of live TV, series, movies, recording and the player menus on a Fire TV stick. Checks: the scripts and their results; leave "CI is green" unticked.
- End the body with:
  ---
  _Generated by [Claude Code](https://claude.ai/code)_
- Write the body to a file in your scratchpad, then run:
  gh api repos/Emrodev/IPVIO-Stream/pulls -f base=dev -f head=claude/player-split -f title="Split PlayerScreen.kt into smaller files (player optimisation phase 3)" -F body=@<file>
  If the call fails, report the exact error.

Final report, in English: branch, commit list, pull request URL as a full link, new files and what moved where, what stayed in PlayerScreen.kt and why, checks run with exact results, checks not run, build and test steps for the maintainer, remaining risks.
````
