# T-171: Reload playlist from the home screen (issue #232)

**Status:** option A approved by the maintainer and implemented (not compiled, not device tested). Earlier: plan only, because it is a new visible button on the home screen (CLAUDE.md section 6, UI strings in 15 languages).
**Issue:** #232, "Feature request: Reload/update playlist from homescreen". Wish: a quick reload, especially of Live TV.
**Behaviour entries:** none for a home reload button yet.

## Goal

A button on the home screen starts the playlist reload at once (the same as the Settings reload), so the live channels and guide can be refreshed without going to Settings.

## Checked on origin/dev (a791ba3)

- `HomeScreen.kt:710`: a `reload` lambda already exists (`PlaylistStore.load(ctx, u, false)` for the saved playlist). It is used by the existing reload action, so the code path exists.
- The home header (`Header.kt`, `HeaderBar`) has round icon buttons (bell, profile) in one glass group (B-109).
- A user-started load runs at full speed (`StartupLogic.refreshDelayMs(userStarted = true)` = 0). The loading state is shown by the playlist loading overlay.

## Affected files (if approved)

- `Header.kt` (or the home row of actions): one icon button, English label for the accessibility text (German key in code).
- `HomeScreen.kt`: pass the existing `reload` to the header.
- `Dict*.kt`: new texts in 15 languages.
- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md` must be checked (UI rules; `ui-system` skill).

## Options

**A (recommended): icon button in the header group, calls the existing `reload`.** Smallest change; reuses the path and its checks.
**B: a row action on the home rows ("Reload" under Live TV).** More visible, more layout work on phone and TV.
**C: a Settings shortcut only.** Already exists; the issue asks for home.

## Risks

- A reload while the list is in use: the loading state must block a second load (the loader already has a lock).
- Visible change on every screen size (layout, focus order in the header).

## Open questions

1. Approve option A?
2. Should the button reload only the live part? Proposal: no, the whole playlist (same as Settings), to keep one behaviour.

## Test steps (once implemented)

1. Home: focus the reload button with the D-pad, press OK: the playlist loads, the overlay shows progress.
2. The button is not focusable while a load runs (or it shows the running state).
3. Phone layout: the button is reachable and does not cover the header.

## Test results

- Checks run: code read on `origin/dev` (a791ba3). No build, no JVM test, no device test.

## Implementation (option A)

- `Header.kt`: `ReloadButton` (round header button, `AIcon.Refresh`) as the first icon of the glass group.
- `PlaylistStore.kt`: `reloadActiveAsync(c)`, runs `load` in the store's own scope (the screen's scope would cancel the load when the home screen is left); refuses while `loading` or the load lock is held.
- `HomeReloadLogic.kt` (pure) + `HomeReloadLogicTest.kt` (3 tests, not run).
- No new UI text: the toast reuses the existing key "Aktive Playlist neu laden" (English: "Reload active playlist"), already translated in all languages.
- B-169, CHANGELOG. B-109 (glass group) still holds; its marker is unchanged.
- Open: no accessibility label (the bell has none either). Whole playlist reload, as agreed (question 2). Phone and tablet header: the extra 48 dp icon was not checked on a narrow screen.
