# T-226 – Focus quick fixes from the audit (A1 to A4, B8)

Step 1 of the follow-up of T-225, from `docs/quality/focus-audit-2026-12.md`. Branch `claude/wonderful-tesla-y5i03c` (after T-225).
Maintainer go-ahead: 11 Dec 2026 ("do everything, bigger tasks in their own session").

## Changes

| Finding | Change | File |
|---|---|---|
| A1 | People row of the search: zoom drawn inside the focusable node (same fix as `CastUi.PersonCard` in T-225), so Down no longer jumps to a neighbour with a two-line name | `SearchScreen.kt` |
| A2 | Downloads tab: closing the episode list of a series puts the cursor back on that series' button (before: nothing was focused, the cursor fell into the sidebar) | `DownloadUi.kt` |
| A3 | Downloads tab: the first episode is focused at once when the list opens, then again once laid out (`focusSoon`), instead of after a fixed 150 ms | `DownloadUi.kt` |
| A4 | Detail page, "Remove from “Recently watched”": the cursor moves to the left neighbour (or "Play") before the button disappears | `DetailScreen.kt` |
| B8 | Downloads tab: the Back key closes an open episode list instead of leaving the tab | `DownloadUi.kt`, `FocusReturnLogic.kt` |

No protected name changed. No new text.

## Checks

- Ran: `FocusReturnLogicTest` 5/5 (kotlinc 2.0.21); kotlinc syntax check of the three Compose files (0 syntax errors); behaviour-check, focus-check, ui-check, english-check, protected-check (see commit message).
- Not run: Gradle build, device. Test steps: `docs/BEHAVIOUR-REGISTER.md` B-244.
- Known limit: when content is replaced (A2, A3), the focus is set right after the change, not before it; a single frame in the sidebar may remain until the shared "park the focus" helper of T-230 (audit B1) exists.
- Status: done, not device tested.
