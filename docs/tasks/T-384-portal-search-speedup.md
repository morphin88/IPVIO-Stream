# T-384 – Portal search: page 1 everywhere first, time left and countdown

Follow-up of T-365 (PR #446). PR #446 was merged before this change was pushed, so it comes as its own pull request.

## Goal

On the Shield with the real portal, "harry" read up to 3 pages in many categories and used up the 200-request budget,
so the next two searches ("michael", "altruists") waited about 2 minutes each. Changes:

- Page 1 of every category first; pages 2 and 3 only for categories with more matches and only with requests to spare
  above a reserve of one page 1 everywhere (`StalkerFindLogic.extraPages`). Left-out pages keep the text from counting
  as searched to the end.
- 6 categories at a time (was 4); budget 300 requests per 2 minutes (was 200). Pacing unchanged (at most 10 per second).
- Time left in the progress note ("Portal 40/120 · 0:08 left", from a tenth of the categories on) and a countdown with a
  grey bar while an unfinished search waits for its budget ("Portal search continues in 1:40"). The line is its own
  composable (`PortalLine`), so the one-second clock does not recompose the whole search screen.
- Review (subagent, one round): no blocking findings; three fixed: a further-page job that is retried no longer adds the
  rows it already read twice; no further pages when categories were left out; the clock moved into `PortalLine`.

Emulator, replica mock, three searches in a row on one app start:

| Search | Result |
|---|---|
| harry | 52 of 52 in 16 s, 121 requests |
| sally (right after) | starts at once, done in 15 s |
| altruists (third) | budget used up after 19 categories: "Portal search continues in 1:59" counts down, then all 26 found |

## Changes

- `StalkerApi.kt` (protected area, additions only): `searchCategory` reads pages `from`..`to` and reports `morePages`.
- `StalkerFind.kt`: jobs per category and page range; a second pass for further pages within the budget; progress with a start time.
- `StalkerFindLogic.kt`: `extraPages`, `etaMs`, `clock`, `waitFraction`, `PROGRESS_ETA_NOTE`, `WAIT_NOTE`; 6 at a time, budget 300.
- `SearchScreen.kt`: `PortalLine` (hit count line, time left, countdown, bar) with its own one-second clock.
- `DictT365.kt`: two new rows in 16 languages.
- Tests: `PortalServerSearchTest` (6 new), `SearchPortalNoteTest` (markers moved).

## Not changed

Player, playlist storage and formats, other playlist types.

## Acceptance criteria

1. A second search right after a full search starts at once (no "continues in").
2. While the search runs the line shows "Portal n/total · m:ss left" from a tenth of the categories on.
3. When the request budget is used up the line counts down ("Portal search continues in m:ss") with a grey bar, then the search goes on.
4. Pages 2 and 3 are read only with requests to spare above one page 1 per category.

## Risks

- 6 parallel requests and 300 per 2 minutes on a single-device account: still paced at 10 per second; 429 slows the search down (T-365).
- Fewer second pages: a title only on page 2 or 3 of a category's matches may need a second search a few minutes later.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-414 updated: expected behaviour, markers, test steps 1b and 1c).

## Test results

- `testDebugUnitTest`: all green on the T-365 branch (2870 tests, 0 failures, 2026-12-21); run again on this branch, see the PR.
- `.claude/scripts/behaviour-check.sh`: 0 missing.
- Emulator: see the table above. **Not device tested.**

## Status

Done on the emulator. Needs the maintainer's review (protected area `StalkerApi.kt`, visible change in Search).
