# T-733: Guide, archive and search take over a guide that arrives later

Status: implemented, **not device tested**. Found while checking where else a page has to be left before new data shows (after a
user report about genres). Approved by the maintainer.

## Cause

Several places read the programme of a channel once. What they read before the TV guide was loaded stayed on screen, usually
"No program available", until the page was opened again.

## Change

`rememberGuideStep` counts up when another guide is there (`Xmltv.logoVersion`), after 3 s without a key, and not while the cursor
is on one of the shows that would change. It is a key for reading again in:

- the rows and the detail panel of the TV guide (`PlayerGuide.kt`)
- the archive page and the archive in the player (`ArchivePage.kt`, `PlayerArchive.kt`)
- the programme hits and the "on now" line of the search (`SearchScreen.kt`), and "Search the TV guide" (`GuideSearch.kt`)

A programme that is there is never replaced by an empty answer. Live TV and Home already followed a new guide.

## Affected files

The five above, new `GuideStep.kt`, `GuideStepLogic.kt`, `GuideStepLogicTest.kt`.

## Risks and limits

- When a guide arrives, only what is on screen is read again; channels without a guide entry can ask the provider once more
  (not when the last answer was empty a moment ago).
- While the cursor stays on a show, that row, archive or hit list keeps its state.
- After a guide is removed, shows on screen stay until the page is opened again.

## Manual test steps (Fire TV or Android TV)

1. Add a playlist, open the TV guide at once, cursor on a channel: rows with "No program available" fill by themselves after the
   guide is loaded; the cursor stays on its channel, the panel on the right shows the running show.
2. The same with the cursor on a show: its row stays, other rows fill. Up/Down keep working.
3. While the panel "no guide data" shows and its button has the cursor: when data comes, the cursor returns to the channel row.
4. Archive page on a channel without shows, then load the guide (Settings > Live TV on a second visit, or wait for the timer): the
   days appear; the cursor stays in the channel list.
5. Archive in the player: the same; with the cursor on "no past shows" it moves to the day list when days arrive. The cursor
   never jumps by itself from the channels to the shows after a later guide.
6. Search a show title right after the start: hits appear when the guide is there; with the cursor on a hit nothing moves.
7. "Search the TV guide": the same.
8. All pages with a guide that is already loaded: unchanged.

## Test results

- `testDebugUnitTest`: 5,105 tests, 0 failed, 3 skipped. behaviour-check, ui-check, focus-check, untranslated-check, protected-check: clean.
- No APK and no Android Lint run here. **Not device tested.**
