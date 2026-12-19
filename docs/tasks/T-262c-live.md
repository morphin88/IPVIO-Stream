# T-262c: Sports Hub Live (step 3 of T-262)

- **Status:** implemented, not device tested, not built. Branch `claude/t-262c-live` (from `claude/t-262b-overview`). No pull request.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 3. Decisions used: D1, D2, D4 (flat list, same order as before). D5 (reminder, hide results, Archive) not approved and not built.

## Goal

Live as a flat list with the league in each row, the competition dropdown kept, the sport bar from step 1 above it.

## Changes

- `SportFilterLogic.kt`: `liveOrder` (favourites, popularity, competition, start) and `competitions` (unique, most popular first), both pure.
- `SportUi.kt`: new `LiveRow` (competition logo and name, home, score, away, status badge, play mark or "No channel", star).
- `SportHub.kt`: `HubLive` uses the two helpers and `LiveRow`, shows "Live now · N" beside the dropdown. `groupedGames` stays for Schedule.
- `DictT262.kt`: one new text, "No channel" (9 columns); TRANSLATION-QUEUE entry.
- Not changed: storage, keys, player and IPTV code, `hub.select`, empty page and "Next up".

## Left out, on purpose

- The key hints line at the bottom (OK, long OK, Menu): Live rows have no long-OK or Menu action today, and the new actions (reminder, hide results) are D5 and not approved. A hint for actions that do not exist would be wrong.
- Row height 56 design units: rows use the shared `FRow` (min height by content); not measured.

## Risks

- Focus path dropdown > first row and the column widths (210 / 110 / 110 dp units) are **unverified**.
- A long competition name is cut after one line.

## Test results

- `SportFilterLogicTest` and `SportHubLogicTest`: 33/33 (kotlinc 2.0.21, JUnit 4.13.2, run here).
- Syntax of `SportHub.kt`, `SportUi.kt`, `DictT262.kt` parsed with kotlinc (no syntax error).
- Check scripts: see WORK_STATE.
- Not run: Gradle, Compose compile, device. Device steps: B-352.
