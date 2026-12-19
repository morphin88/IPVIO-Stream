# T-262d: Sports Hub Schedule (step 4 of T-262)

- **Status:** implemented, not device tested, not built. Branch `claude/t-262d-schedule` (from `claude/t-262c-live`). No pull request.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 4. Decisions used: D1, D2, D4 (flat list). D5 (reminder, bell marker, hide results, Archive) not approved and not built.

## Goal

Schedule with day chips instead of the date stepper, a heading with the full date, and rows with kick-off time, competition, teams with crests and channel count.

## Changes

- `SportFilterLogic.kt`: `SCHEDULE_RANGE` (-7..14), `scheduleChips` (-1..5 plus the chosen day), `dayChipKind`, `scheduleOrder` (kick-off, popularity, name); pure.
- `SportUi.kt`: `DateSelector` reused: new optional parameter `chips`; with it the bar shows these day chips and a calendar button (dropdown of the whole range). Without it the bar is unchanged (it had no other caller). New `ScheduleRow`.
- `SportHub.kt`: `HubSchedule` uses `DateSelector`, shows the heading (relative word, full date, number of games) and a flat list; `HubMemory.day` kept. The helper `groupedGames` (no caller left) is removed.
- `Epg.kt`: `fullDayLabel` (pattern "EEEE dd.MM.yyyy", chosen language and time zone).
- No new text: the chips and the heading use existing keys (Yesterday, Today, Tomorrow, "No channel"). No TRANSLATION-QUEUE entry needed.
- Not changed: storage, keys, player and IPTV code, `hub.select`, the per-league loading (B-017 marker `got[l.path] = part` untouched), empty and error pages.

## Visible change

The Schedule list was grouped by competition with headers; it is now one list ordered by kick-off time (the plan's D4 recommendation and the draft), with the competition in each row.

## Left out, on purpose

Bell marker and "Remind me" (D5, new feature, not approved).

## Risks

- Eight chips plus the calendar button may not fit a narrow phone width: with chips the row scrolls sideways (`horizontalScroll`); the look and the focus scrolling are **unverified**.
- The `DropdownPill` label "Datum" is not shown (icon form), so it needs no translation.
- Focus path sport bar > chips > first row is **unverified**.

## Test results

- behaviour-check 773 markers, 0 missing; ui-check 0 over baseline; protected-check clean; english-check: only translation keys.
- **JVM tests not run** in this session (running the downloaded kotlinc was denied). `SportFilterLogicTest` has 8 new tests for `scheduleChips`, `dayChipKind`, `scheduleOrder`; they need a run by CI or the maintainer.
- Not run: Gradle, Compose compile, device. Device steps: B-353.
