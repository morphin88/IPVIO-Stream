# T-127 Design stage C, package 6: Season numbers and download ring

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-5-poster-seasons-ring` (from `ui/redesign`). Depends on T-122, T-118. Approved by the maintainer ("go on").

## Goal
DESIGN.md 4.2: seasons are round numbers only. DESIGN.md 4.5: downloads show a ring that fills.

## Affected files
| File | Change |
|---|---|
| `DetailScreen.kt` | `SeasonEntry`: a 64 dp circle with the season number; white with dark ink on focus, accent tint and line for the shown season; the list column is 96 dp wide (before 250 dp). Same focus requester, same Right and OK handling |
| `Visuals.kt` | New `ProgressRing(fraction, modifier, ringSize)`: thin track, accent arc from the top |
| `DownloadUi.kt` | The download list shows the ring (18 dp) in front of the status while a download runs or is paused; the text stays |

## Not in this package
- **Posters without title:** the maintainer's brief said poster titles stay, so none was removed.
- **Loading screen counters** (channels, movies, series counting up): the playlist core (`PlaylistStore.kt`, protected, also changed by the database branches) does not expose live counts while it loads. Needs a plan for the core first.
- **Detail download button** keeps its text "Lädt N %"; the ring is only in the download list.

## Interpretations (tell the maintainer)
- The texts "Staffel N" and "N Folgen" are no longer shown in the season list (only the number). The episode list on the right still shows the episode numbers. Dictionary keys stay (unused keys are harmless).
- The episode pane gets about 154 dp more width.

## Risks
- Visible change on the detail page of every series. No type check here; CI and Android Studio will show a compile error.

## Device test steps
1. Open a series with several seasons: the left column shows round numbers 1, 2, 3 …; the shown season has an accent line, the focused one is white with a dark number.
2. Right or OK on a season: the episodes of that season show and focus jumps to the first episode (as before). Left from the episodes returns to the season column.
3. A series with one season: one round "1".
4. Start an episode download, open Settings > Downloads (or the download list): a ring fills in front of "Loads N %"; paused shows the ring at its place; finished shows no ring.

## Test results
- Syntax check with kotlinc 2.0.21: 20 messages before and after (one more run), no new error.
- `.claude/scripts/ui-check.sh`: exit 0.
- Not built, not device tested.
