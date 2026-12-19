# T-225 – Cursor (focus) goes back to the right place

Maintainer report (11 Dec 2026): the D-pad cursor often lands on the nearest element instead of the one that was chosen before.
Examples: the settings tab bars, the director chip and the cast row on the detail page, the sidebar that lights up for a moment
when the cinema view closes. Branch `claude/wonderful-tesla-y5i03c` from `dev`.

## Goal

1. Fix the four reported cases at their cause (bug fixes, no planning phase).
2. A check that finds the same kind of focus bug in the code without a device.
3. A list of the remaining "last chosen element" gaps for a second step (needs approval: visible behaviour on many screens).

## Analysis (causes, checked against the Compose 1.12.1 sources of BOM 2026.09.00)

How Compose moves the cursor: it searches **geometrically** for the nearest element in the pressed direction, first among
the siblings in the innermost focus group of the focused element. A "go back to the chosen element" rule (`enter` /
`onEnter`) runs only on a focus group (`focusGroup()`); `FocusTargetNode.fetchFocusProperties` reads `focusProperties` only up
to the next focus target, and `performCustomEnter` runs on the focus group around the newly focused element.

| # | Report | Cause | Fix | File |
|---|---|---|---|---|
| 1 | Settings > View: "Cards" open, Down into the page, Up: cursor on "Sidebar". Settings > Player: "Extra picture" open, Up: cursor on "Clock on screen" | The tab row had `focusProperties { onEnter = … }` but no `focusGroup()`. Compose never ran the rule; the geometric search picked the tab above the focused row. B-180 (T-167) never worked | `.focusGroup()` after the rule; the redirect is wrapped in `runCatching` (the rule now really runs) | `SettingsTabs.kt` (all settings tab pages, Archive days, View live bar) |
| 2 | Detail page / cinema view: OK on a director, Back: cursor on "Play" or on the title row, not on the director | Only cast cards and similar titles were stored in `DetailFocus.last` ("c:", "s:"). In the cinema view the director chips exist only while the detail is pushed up | New key "d:" for director chips; the restore focuses the chip; in the cinema view the detail asks to open first (`onRestoreOpen`) | `DetailScreen.kt`, `BrowseScreen.kt`, `FocusReturnLogic.kt` |
| 3 | Detail page: Down from the first cast card jumps to the second person instead of to "Similar titles in your playlist" | The person card grew by 8 % with `graphicsLayer` *before* `clickable`, so the focus search saw the zoomed rectangle. A neighbour with a two-line name or a role is taller and then counts as "below" (`TwoDimensionalFocusSearch.isCandidate`, Down: top and bottom further down). The search looks inside the row first, so it took the neighbour | Zoom drawn inside the focusable node (`graphicsLayer` after `clickable`): the focus search sees the real size, same-row cards never count as below | `CastUi.kt` (`PersonCard`) |
| 4 | Cinema view: Back or Up from the detail: the sidebar icon (Series) lights up for a moment, then the cursor is on the title | `open = false` removed the focused button at once; the focus request for the title card came 60 ms later. In between the focus fell back to the sidebar (likely through the sidebar group's enter rule) | Focus the title card first, then close; the delayed request stays as a fallback | `BrowseScreen.kt` (`CinemaView`) |

The visible look of the person card is unchanged (same zoom). Only the default press/focus overlay of `clickable` is now drawn
at the real card size instead of the zoomed one (a faint 10 % darkening, the app sets no own indication).

## Automatic check

`.claude/scripts/focus-check.py` (read only, no device): reports every `focusProperties` with an enter or exit rule whose
chain has no `focusGroup()` / `focusTarget()` as first focus target after it. Before this task it reported `SettingsTabs.kt:66`;
now 0 findings. Run it with the other checks before a UI change.

What a static check cannot see: geometric choices (case 3), timing (case 4) and missing memory (case 2). Those need the device
steps in B-243. Instrumented Compose UI tests (`createComposeRule`, D-pad key injection) could cover them, but they need new
test dependencies and an emulator in CI: approval needed (CLAUDE.md section 6), not done.

## Remaining gaps (proposal for step 2, not done, needs approval)

Full list of the whole-app review: `docs/quality/focus-audit-2026-12.md` (findings A1 to A6, B1 to B8, C1 to C3, suggested order).

Same pattern "the nearest element instead of the last chosen one" (from reading the code, not device checked):

- Detail page: Up from "Similar titles in your playlist" to the cast row lands on the card above, not on the last focused cast card (and back).
  Fix idea: `Modifier.focusRestorer()` (stable in Compose 1.12) on both rows.
- Person page tabs ("Overview", "Filmography"), Sports Hub top tabs and filter pill rows: no memory of the chosen tab when the
  focus comes back from below. Fix idea: the same `focusGroup()` + enter rule as `SettingsTabBar`, or `focusRestorer()`.
- Other cards that zoom with `graphicsLayer` before `clickable` (`PosterCard`, `LiveCard`, `DetailPill`, home tiles) are safe
  while the cards of one row have the same height; a row with mixed heights would show case 3 again.

## Checks

- Ran: `FocusReturnLogicTest` 4/4 (kotlinc 2.0.21, JUnit 4.13.2); `focus-check.py` 0 findings (1 before the fix); syntax check
  of the five changed Kotlin files with kotlinc (0 syntax errors; unresolved Android symbols only); `behaviour-check.sh`,
  `ui-check.sh`, `english-check.sh`, `protected-check.sh` (see commit message).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-180 and B-243.
- Status: done, not device tested.
