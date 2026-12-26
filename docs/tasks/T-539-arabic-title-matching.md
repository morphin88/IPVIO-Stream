# T-539 - Matching names with Arabic letters

Issue #373, point 3. The maintainer asked for the pull request on 2026-12-22.

## Goal

Series and movies whose playlist name is Arabic or two-language find their TMDB entry. Matches that exist today do not change.

## Change

- `MatchLogic.retries` (pure): for a name with Arabic letters, the shorter forms to search after the full name found nothing: without the dubbed or subtitled note, then each side of a two-language name (split where the script changes, only when it changes exactly once).
- `MatchLogic.pickRetry`: for one side alone only a hit with the name of one of the two sides counts.
- `MetaRepo`: the retries run after the year retry of B-194, only when the results are empty. A failed request stores nothing (T-381).
- `MATCH_V` 2 to 3. `MatchLogic.missStands` keeps a stored "not found" whose name has no retry, so only the others are searched again, once.

## Affected files

`MatchLogic.kt`, `Meta.kt`, `MatchLogicTest.kt`, docs.

## Acceptance criteria

- The examples of the issue comment produce the expected shorter names.
- A title that was found before keeps its TMDB id.
- A name without Arabic letters sends the same requests as before.

## Risks

- One side of a name can be the original of a local version of a format; that version then gets the original's data.
- A wrong hit for a name without its note: the first TMDB hit is taken, as for any title.

## Not covered

Spelling variants of Arabic letters, names only in Arabic, season or part numbers in a name, the actor filmography (point 2 of the issue).

## Tests

`MatchLogicTest` (new cases for T-539). Full `testDebugUnitTest`: 3815 tests, 0 failed, 2 skipped; `assembleDebug` builds.

## Device run (2026-12-24)

Android TV 11, 2 GB RAM, one Xtream playlist with 48,808 movies and series. Start: the stored data of the build before this change.

| Stored "not found" | Before | After |
|---|---|---|
| Series with Arabic letters in the name | 4,391 of 8,217 | 3,354 of 8,218 |
| Movies with Arabic letters in the name | 4,625 of 6,868 | 4,203 of 6,871 |
| Other series / movies | 166 / 2,507 | 167 / 2,507 |

- 1,632 stored "not found" entries were searched again; 1,463 of them were found (1,038 series, 425 movies).
- The whole pass: 4,341 TMDB requests, 901 s (includes the country details and a few new titles).
- No title found before changed its TMDB id. This is expected: found titles are not searched again.

Wrong matches seen:

- Random sample of 60 new matches (20 for each of: two languages with a dubbed or subtitled note, Arabic only with a note, two languages without a note), judged by year and summary: 3 look wrong, one in each group.
- 14 of 1,003 names marked as dubbed matched a work whose original language is Arabic. Such a match is suspect, though some can be right.
- 4 of 429 new matches with a year in the name differ from that year by more than one.

Not checked on the device: that a restart sends no new requests for the titles still not found, the posters on screen (the stored data was compared), a Fire TV.
