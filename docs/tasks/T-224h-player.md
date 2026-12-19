# T-224h – Player on phone and tablet (audit V1-V7, V9, V10, V13, V15, V17)

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` section 10).
Depends on: T-224a (`isTouch`, `touchMin`, `touchHeight`, `tapOrHold`) and T-224e (guide picker wording). Branch `claude/t-224h-player` is based on
`claude/t-224g-detail` (PR #324; #318 to #324 open, `origin/dev` already contained): **merge only after #324 (and with it #323, #322, #319)**.

**Protected area.** `PlayerScreen.kt` is protected (`CLAUDE.md` sections 5 and 6). The maintainer approved this plan scope on 11 Dec 2026
(audit section 14: "Player: approval of T-224h as a plan"). Every change is guarded by `isTouch()` (or by a function that returns the TV
value for TV), playback, retry, zapping and tuning code stay as they are. No preference key, file name, route, manifest component or German
UI key is renamed. Maintainer review of this pull request is required.

## Goal

By touch, in landscape, the player can switch channels (list and guide), open and close every panel, scrub, use audio, subtitles and next
episode, and the controls do not vanish while they are used. TV and Fire TV keep their code paths.

## Plan (step A): one row per finding

| Finding | File (today) | Minimal touch change | Risk | Test |
|---|---|---|---|---|
| V1 channel list button | `PlayerScreen.kt` live bar (`PRoundButton` row, before the chosen buttons) | touch only: round button "Senderliste" (icon `AIcon.Lists`) first in the live row; click: `controls = false; openChannels()` (same call as Left) | none for TV (not drawn); on touch the row has one more button | B-234 step 2 |
| V2 guide button | same row | touch only: round button "TV-Guide" (icon `AIcon.Grid`); click: `controls = false; showGuide = true` (same as Right) | as V1 | B-234 step 2 |
| V3 gesture closure | `PlayerScreen.kt` tap `pointerInput(cur.live)` | key the input on `PlayerTouchLogic.gestureKey(touch, itemId, step)` (constant on TV) so `zap()` reads the current `curIdx` and the seek step is the current one | probable bug, device check; a key change restarts only the gesture detector | `PlayerTouchLogicTest`, B-234 step 3 |
| V4 hide timer | `PlayerScreen.kt` root `Box` | touch only: `Modifier.touchInteract` (initial pass, never consumes) sets `interact`, at most every 250 ms (`PlayerTouchLogic.shouldPing`); also keeps the channel list (15 s) and the guide (180 s) open while scrolled | state write on pointer events, throttled | B-234 step 4 |
| V5 tap closes | tap handler; `PPanelFrame`, channel list columns, archive panel | tap on the picture closes the open panel (`closePanel`) or the channel list (`PlayerTouchLogic.tapAction`); panel, list and archive frames swallow taps (`Modifier.touchSwallow`) so a tap on their padding does not close them. Guide: **no** tap-close (the grid has many non-clickable parts); a "Close" pill in its header instead (touch) | a tap on an empty part of a panel must not close it (swallow modifier) | B-234 step 5 |
| V6 panel height, scroll | `PlayerControls.kt` `PPanelFrame`, `PlayerArchive.kt` | height from the real screen height divided by the density factor on touch (`PlayerTouchLogic.panelMaxDp`, app dp), TV value unchanged; panels with plain rows scroll (`scroll = true`), panels that hold a `LazyColumn` do not (nested scroll would crash) | wrong height formula; scroll inside `PPanelFrame` only for non-lazy panels | `PlayerTouchLogicTest`, B-234 step 6 |
| V7 categories pill | `PlayerLive.kt` channel list header (`LazyRow` of pills) | touch only: first pill "Kategorien" runs `onShowCats(true)` (same as Left); in the category column a tap also selects the category (`PCatRow`: the category follows the focus on TV, touch has none) | none | B-234 step 7 |
| V9 guide category tap | `PlayerGuide.kt` `GuideCatRow` caller | touch: the click sets `catIdx = ci` (TV: focus request as before) | none | B-234 step 8 |
| V10 time window drag | `PlayerGuide.kt` grid | touch only: horizontal drag on the grid shifts `winStart` (`PlayerTouchLogic.dragWindow`, clamped like the key path) | drag over a clickable block must not start a tap; vertical scroll of the list stays | `PlayerTouchLogicTest`, B-234 step 8 |
| V13 archive tap | `PlayerArchive.kt` rows | touch: a tap on a channel row selects it, a tap on a day row selects it (state `selCh`, `selDay`); the focus move stays for TV | none | B-234 step 9 |
| V15 live pause | `PlayerScreen.kt` live row | touch only, only when the live buffer works (`LiveTimeshift.active`): round "Pause" / "Abspielen" button (`togglePlay`) | none | B-234 step 3 |
| V17 touch sizes | `PlayerControls.kt` `PRoundButton`, `PSkipPill`, `PSeekBar` | `PRoundButton`: size at least `touchMin()`; `PSkipPill` height `touchHeight(38.dp)`; seek bar height `touchHeight(32.dp)` | the live row grows taller on a phone; bar and labels still fit (device check) | B-234 step 1 |

New texts: none. All labels are existing keys with 16 languages ("Senderliste", "TV-Guide", "Kategorien", "Schließen", "Pause", "Abspielen"), so no new `Dict*` file.

## Open (not done here, reasons)

| Finding | Why open |
|---|---|
| V8 long press in the channel list | **done in T-224m** (`docs/tasks/T-224m-player-v8-v11.md`, B-239) |
| V11 guide picture and detail take 238 dp | **done in T-224m** (`docs/tasks/T-224m-player-v8-v11.md`, B-239): touch only, no picture, lower header |
| V12 minimum block width and two-step tap in the guide | not in the approved scope |
| V14 channel numbers | accepted in the audit |
| V16 time bubble while dragging | not in the approved scope |
| V18 error box and trailer dialog without "Close" | not in the approved scope |
| V19 first button looks selected | not in the approved scope |
| V20 key hints ("Left: channel list ...") | would need new texts; not in the approved scope |
| V21 multi view pills | not in the approved scope |
| Guide tap to close | no safe empty area; the header pill replaces it |

## Changes (step B)

See the register entry B-234 and `CHANGELOG.md` (Unreleased) for the final list of files; new files `PlayerTouchLogic.kt` (pure decisions) and
`PlayerTouch.kt` (the two modifiers).

## Checks

- Ran: `PlayerTouchLogicTest` 9/9 (kotlinc 2.0.21, JUnit from the Gradle lib folder); syntax read of the seven changed Kotlin files with kotlinc (no parse error; unresolved Android symbols only); `behaviour-check.sh` 578 markers, 0 missing; `ui-check.sh` 0 over baseline; `protected-check.sh` no change; `english-check.sh` lists existing German keys only (no new text).
- Not run: Gradle build, unit tests in Gradle, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-234.

## Result

Done as planned, **not device tested**. Changed: `PlayerScreen.kt` (root pointer helper, gesture key and tap action, three touch buttons; no playback, retry, zapping or tuning line touched), `PlayerControls.kt`, `PlayerLive.kt`, `PlayerGuide.kt`, `PlayerArchive.kt`, `PlayerSettingsPanels.kt`; new `PlayerTouchLogic.kt`, `PlayerTouch.kt`, `PlayerTouchLogicTest.kt`.
Risks to look at on the device: the extra buttons make the live row wider (it scrolls); the guide header is crowded with the added close button; `touchSwallow` must not block taps on rows inside panels; a drag on the guide grid must not trigger a tap on a show.
