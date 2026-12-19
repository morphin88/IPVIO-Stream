# T-262h: Sports Hub quick settings panel (step 8 of T-262)

- **Status:** implemented, not device tested, not built. Branch `claude/t-262h-quick-settings` (from `claude/t-262g-archive`). No pull request.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 8. Draft: `docs/design/sports-hub/quick-settings.png`. Maintainer approvals of 16 Dec 2026 (see `WORK_STATE.md`): all plan decisions as recommended, D5 approved including the new rows of the panel.

## Goal

A side panel behind the icon button at the end of the tab bar with the settings used most: alerts for games of your teams, delay, reminder for games you marked, score overlay, Hide results, start area, and a link to Settings > Sports Hub.

## Analysis (from the code)

| Setting | Where it lives | Used by the panel |
|---|---|---|
| Alerts for your teams' games | `SportAlerts.enabled`, `setEnabled`, key `on` of `ipvio_sportalerts` | `ToggleRow` |
| Delay | `SportAlerts.delaySec`, `DELAYS`, `cycleDelay`, key `delay` | `SelectRow` |
| Reminders (T-262f, B-356) | `SportAlerts.reminders`, key `reminders`; shown by `SportAlerts.run` via `SportReminderLogic.due` | new switch |
| Score overlay | `SportAlerts.miniOn/miniPos`, `setMini`; the full dialog `ScoreOverlayDialog` (from the player and Settings) is unchanged | `SelectRow`: Off + 4 corners |
| Hide results | `SportHubPrefs.hideResults`, key `hideResults` of `ipvio_sportset` | `ToggleRow` |
| Start area | `SportHubPrefs.startTab` and `hiddenTabs`, `SportHubLogic.resolve/visible` | `SelectRow` |
| Settings page | `SportSettingsPage` (`SportSettings.kt`) | gets the reminder switch too; nothing removed |

## Changes

- `SportQuickLogic.kt` (new, pure): row order, default of the stored switch (`remindersOn`, missing = on), mapping of the score overlay row (off + four corners).
- `SportReminderLogic.kt`: `dueIf(on, list, now)`. `SportAlerts.kt`: `remindersOn` (new additive key `remindersOn` in `ipvio_sportalerts`, default on, read in `init`), `setRemindersOn`; `run` uses `dueIf`. Stale reminders are still dropped while the switch is off; due ones wait.
- `SportQuick.kt` (new): `SportQuickSettings`, a `Dialog` on the right edge (glass, dim 0.25, same pattern as `ScoreOverlayDialog`), the first row takes the focus, Back closes (dialog dismiss), score overlay shows its example while open.
- `SportHub.kt`: the "quick" button opens the panel; "All Sports Hub settings" closes it and calls `onSettings`. `SportSettings.kt`: the reminder switch in the alerts tab, `SPORT_AREA_NAMES` shared with the panel.
- `DictT262h.kt` (5 rows, 16 languages) + `DictT262hTest`; `Lang.kt`.
- Register B-359 (B-350 text updated), TESTING T178, CHANGELOG, TRANSLATION-QUEUE.

## Checks

- Run: JVM tests `SportQuickLogicTest` (6), `SportReminderLogicTest`, `DictT262hTest` (7): 28/28 with kotlinc 2.0.21 and JUnit 4.13.2 from `/opt/gradle-8.14.3/lib`.
- Not run: Gradle, Compose compile of `SportQuick.kt` (type errors possible), device.

## Gaps to the draft (none blocking)

- The draft shows "Reminder for games you marked" as a selection ("15 min before"); ours is a switch (as the maintainer asked), the lead time stays ten minutes.
- No "NEW" badges, and no description lines under Delay, Score overlay and Start area (`SelectRow` has none).
- The panel is a dialog on the right edge, 380 dp wide (draft: 470 px = about 353 dp); it dims the hub (dim 0.25) instead of the stronger shade of the draft.
- The first-row focus uses a `FocusRequester` on a wrapper `Box` (moves the focus to the row inside): **unverified** on device.
- Focus after closing: the dialog returns it to where Compose puts it; if it lands elsewhere than the icon button, `HubFocusRestore` may need the button added. Device test.

## Risks

- The overlay row turns the score overlay on when a corner is chosen (the full dialog keeps separate on and off pills).
- A reminder set while the switch is off is stored and shows when the switch is turned on, if the start is not more than 30 minutes past.
