# T-275g: Discover first-run intro and setup step for new users

- **Status:** implemented on branch `claude/t-275-discover` (own commit, no pull request, on request). **Not device tested.**
- **Parent:** T-275 IPVIO Discover. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`, sections 4 (point 3 "First run"), 6, 7, 8, 9 (criterion 7), 11 (D3). Previous steps: `T-275ab-…`, `T-275c-discover-pool.md`, `T-275d-discover-settings.md`, `T-275e-discover-menu-and-screen.md`, `T-275f-discover-picker-and-results.md`.
- **Depends on:** T-275e (screen states, `DiscoverGate`), T-275f (picker). Used by T-275h (backup of `ipvio_discover`, docs, release notes).

## Goal

Plan section 7, row g: (a) a setup step for new users after the first playlist, which stores a choice `on` in `ipvio_discover`; (b) a first-run intro in the Discover screen for users who open Discover for the first time. One full-screen intro with three short lines (what it does, what it learns from, that it is optional) and three pills "Turn on Discover", "Customize", "Skip for now"; no dialog stack (design brief section 4, point 3).

## Decisions taken here (confirmed by the maintainer, 17 Dec 2026)

The three decisions below were confirmed by the maintainer on 17 Dec 2026 (relayed by the T-275g session and confirmed again directly in the T-275h session).


- **No new stored key.** The marker for "has answered" is the existing main switch `on` of `ipvio_discover`: no stored value = never answered = intro. Each answer stores `on` (`DiscoverStore.setFlag`), so the intro does not come back, and a new user who answered in setup never sees it in the screen. A separate "intro seen" key would be new storage and would also have to be added to the backup in T-275h; the existing key already carries the information. Users who switched Discover in Settings (stored value) also skip the intro: they already decided.
- **"Skip for now" stores off.** Without a stored value a new user would count as on (`DiscoverSettingsLogic.effectiveOn` assumes an existing user, D3 reading), so skipping must be written down. For an existing user in the screen this turns Discover off: the screen shows "Discover is off" with "Turn on" (focused), and the menu entry is hidden after leaving (or dimmed, B-336). Back on the setup step counts as "Skip for now". Alternative (skip without storing, intro again next time) not taken, because in setup it would leave new users on.
- **"Customize" stores on**, then opens Settings > Discover, where "Use Discover" shows on and can be switched off. This keeps the value the page shows equal to the stored one (criterion 7: setup, Settings and screen change the same value).
- **How a "new user" is recognised** (setup step, `DiscoverIntroLogic.askInSetup`): all of (1) the app started without a stored playlist (`PlaylistStore.savedUrl == null`, the add screen opened on its own), (2) the add screen closed with a playlist (not cancelled), (3) fresh install: Android's `firstInstallTime == lastUpdateTime` (installed, never updated), (4) no stored `on` in the active profile, (5) a TMDB key works (`MetaRepo.enabled()`). Condition (3) keeps existing users out even when they removed every playlist and add one again (they updated at least once). It errs on the safe side: a user who installed an older version without a playlist and updated later is treated as existing (no step; Discover follows D3 and the intro in the screen asks).
- **Where the step lives:** not inside `AddPlaylistScreen.kt` or `ContentChoiceScreen.kt` (plan section 8 named both as options). The content choice runs inside the playlist load, and the step comes after the load, when `MainActivity` closes the add screen (`adding` → false). The step is one more branch of the screen `when` in `MainActivity` (it replaces Home like the add screen does), so both setup screens stay untouched for everybody.

## What was built

- `DiscoverIntroLogic.kt` (new, no Android imports): `Answer` (TURN_ON, CUSTOMIZE, SKIP), `storedOn`, `opensSettings`, `BACK`, `showIntro(keyWorks, stored)`, `askInSetup(...)`, the 7 texts, `newTexts()`.
- `DiscoverIntro.kt` (new): `DiscoverIntro` (the `EmptyState` picture with the sparkle icon, title and first line, then the two other lines in the same style, then three `PillButton`s in a `FlowRow` that wraps on a phone), `discoverAnswer` (stores `on`, `DiscoverGate.changed()`), `DiscoverSetupStep` (full screen, page background with the vignette as "Add playlist", focus on "Turn on Discover", Back = skip).
- `DiscoverScreen.kt`: the ready state shows the intro while `showIntro` holds; "Turn on Discover" → picker, "Customize" → Settings > Discover, "Skip for now" → off state with the focus on "Turn on". The picker (and so the candidate pool) is not composed while the intro shows.
- `MainActivity.kt`: `noPlaylistAtStart` (remembered from the existing `savedUrl` read at start), `discoverSetup` decided in the existing `LaunchedEffect(adding)` when the add screen closes (reads the package install times and one small preferences file only then; nothing at app start), the screen branch `discoverSetup -> DiscoverSetupStep`, Home not composed underneath (`homeIsBase` gets `adding || discoverSetup`), "What's new" not over the step, screen name "Discover setup" for the timer.

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/DiscoverIntroLogic.kt` | new, pure rules and texts |
| `app/src/main/java/com/ipvio/stream/DiscoverIntro.kt` | new, intro and setup step composables |
| `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt` | intro in the ready state, refocus after "Skip for now" |
| `app/src/main/java/com/ipvio/stream/MainActivity.kt` | setup step after the first playlist (new users only) |
| `app/src/main/java/com/ipvio/stream/DictT275.kt` | 7 new rows in all 15 languages |
| tests | new `DiscoverIntroLogicTest` (5); `DiscoverSettingsLogicTest` orphan check knows the new rows |
| docs | `BEHAVIOUR-REGISTER.md` B-361 (new), B-360 marker and step 1, B-336 step 2; `TESTING.md` T180; `CHANGELOG.md`; `WORK_STATE.md` |

## Stored data

No new key, file or format. The answer writes the existing key `on` of `ipvio_discover` (T-275b), as "Use Discover" and "Turn on" already do. `Backup.NAMES` unchanged (T-275h, D5).

## English labels (for docs and release notes)

"Not sure what to watch?" / "Discover suggests five titles from your playlist that fit your mood and your time." / "It learns from your reactions and your history, only in this profile." / "Discover is optional. You can change this any time in Settings > Discover." / pills "Turn on Discover", "Customize", "Skip for now".

## Design (ui-system, Impeccable Operate)

Only existing parts and tokens: `EmptyState` (DESIGN 4.5 Empty: ghost posters with the icon), `PillButton` (4.1, glass at rest, white focus), `Tok.TextLow` and the `EmptyState` text size for the two extra lines, page background `Bg` with the vignette of "Add playlist" (4.6), `screenEnter` (hard cut as the other screens). No new colour, radius or token; no emoji; no dialog. `ui-check.sh`: 0 over baseline. The design brief was applied as written; no design interview was held in this chained session.

## Acceptance criteria

1. New users (fresh install, first playlist, working key) are asked once after the first playlist; their answer is stored in `on`. Met in logic (tested) and code; not run on a device.
2. Existing users never see the setup step; the add screen and content choice are unchanged. Met in code (conditions tested; setup screens not edited).
3. Users opening Discover without a stored choice see the intro once; any answer stores a choice. Met in logic (tested) and code.
4. "Customize" opens Settings > Discover; all three places change the same value `on` (plan criterion 7). Met in code.
5. Without a working key: no setup step, the screen keeps "No TMDB key". Met (tested).
6. Nothing at app start; nothing computed while the intro shows. Met in code.
7. Every new text in all 15 languages. Met (test, pre-release translation check).

## Test results

- JVM (kotlinc 2.0.21, JUnit 4.13.2, scratch `Kind`/`Item` stub): `DiscoverIntroLogicTest` 5/5; all Discover tests 83/83.
- Compose files (`DiscoverIntro.kt`, `DiscoverScreen.kt`, `MainActivity.kt`) not compiled here: CI.
- Checks: see WORK_STATE (behaviour-check, english-check, protected-check, ui-check, focus-check, pre-release translation check, CI run).
- CI `build.yml` run 50036148965 on a017d4a7 (all unit tests, debug build): green.

## Open points

- Device test B-361 (needs a real fresh install for the setup step: uninstall first; `adb install -r` counts as an update).
- Native-speaker review of the 7 new texts.
- Carried over, not decided here: D3 reading; place of "Discover" in the menu; `autoUpdate` not wired; "Start genre detection" from the coverage note (own task).
