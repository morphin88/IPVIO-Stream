# T-633 Small usability points

Issue #526, all seven points approved by the maintainer on 25 December 2026. One follow-up of T-630 (#525) is included.

## Goal and changes
| Point | Change | Files |
|---|---|---|
| Main button with "Untagged" | The text leaves out an unknown language | `PlayLangLogic.kt`, `DetailScreen.kt` |
| "More languages" with one entry | A fifth language has its own button | `PlayLangLogic.kt` |
| Season row cut at the edge | An arrow beside the row | `DetailScreen.kt` |
| "Show all" of "Top 10 today" | The link is named "Trending" | `HomeScreen.kt`, `HomeParts.kt` |
| Home "Live TV" row | One card per channel | `HomeLiveRowLogic.kt` (new), `HomeScreen.kt` |
| Home without channels | "Restore backup", "Switch profile" | `EmptyHomeLogic.kt` (new), `HomeScreen.kt`, `MainActivity.kt`, `AddPlaylistScreen.kt`, `AddPlaylistStepLogic.kt`, `DictT633.kt` (new), `Lang.kt` |
| "Continue watching" | "Undo" for 8 seconds | `ResumeUndo.kt`, `ResumeUndoLogic.kt` (new), `Store.kt`, `HomeScreen.kt` |
| TV guide without data (T-630) | No line of the current time behind the panel | `PlayerGuide.kt` |

## Decisions
- **Live TV row:** the card is the version the viewer chose (favorite, otherwise watched last), not the best one: a 4K version may not play
  on the device. Without favorites and history the best one, as in the Live TV list. At most 300 channels are looked at, so the grouping
  never waits for the one over the whole list.
- **Undo:** not in the short message at the bottom, because that takes no cursor. It is kept in memory only; nothing new is stored. The entry
  comes back unchanged; the live sync gives a returned entry the current time (`LiveSyncLogic.trackRecords`), so it is not removed again.
- **"Restore backup"** is left out when only the language filter hides the channels: the playlist is fine then.
- "Switch profile" appears only with two or more profiles.

## Not changed
Storage names and formats, backup, manifest, routes, playback, the Live TV list, "My channels".

## Risks
- The Home row can show fewer cards than before when several versions of a channel are favorites; "My channels" still shows them all.
- The text "Switch profile" is not checked by native speakers in the 14 other languages.

## Acceptance criteria
The test steps of B-953 to B-957 and B-944 pass.

## Documentation
CHANGELOG, B-812, B-944, B-953 to B-957, TESTING T508, WEBSITE.md.

## Test results (25 December 2026)
- `testDebugUnitTest assembleDebug lintDebug`: 4,736 tests, 0 failed; debug build ok; lint 17 errors, all existing.
- behaviour, ui, focus and untranslated checks: no finding.
- Android TV emulator with the mock playlist, old and new build side by side: all seven points and the guide line, results per entry in
  B-953 to B-957. "Undo": the only, the first and the last title, after the time ran out, and after a restart.
- Shield (Android 11, real playlist): "Live TV" row with one card per channel, link "Trending", "Undo" with and without a running trailer.
  Found there: a trailer faded the page out while "Undo" was offered, and the first key only woke the screen. Fixed (`BillboardLogic.calmWanted`).
- Not tested: the other points on a real device, phone and tablet, the row on Movies, Series, Kids and Anime.

## Status
Done in code on branch `fix/T-633-small-usability-points`.
