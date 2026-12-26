# T-387 – Episode details from the Xtream provider

## Goal

Issue #373, point 1: some series play normally, but their episodes have no title, image or description, while other
players show them from the same playlist. `XtreamApi.episodeList` read only season, episode number and address from
`get_series_info`; the series page filled everything else from TMDB, so a series without a TMDB match showed only
"Episode N".

## Changes

- `XtreamEpisodeInfoLogic.kt` (new, pure): reads title, description, image, length, date and rating of an episode, checks
  them, and fills the gaps TMDB leaves. TMDB always comes first.
- `XtreamApi.kt` (protected area, playlist source): `episodeList` also reads the title and the "info" object. Only when one
  series is opened; loading a whole list still skips these fields (T-308).
- `Models.kt`: `Episode.info` (default null, not stored); the compact `EpisodeTable` leaves a list with details as it is.
- `MultiLogic.kt`: merging two sources keeps the details of the first source that has any.
- `DetailScreen.kt`: `metaOf` fills the gaps.
- `docs/testing/mock/mock_iptv.py`: real episode names, some in Arabic, one missing.

## Not changed

Playlist cache format, saved data, the number of requests (the same `get_series_info` answer is read), Stalker and M3U
series, movies, TMDB matching.

## Acceptance criteria

1. A series without a TMDB match shows the provider's episode title, image, length and description.
2. The series name and "S01E05" at the start of a title are removed; a title that all episodes share is not shown.
3. An episode without details still shows "Episode N".
4. With a TMDB match, TMDB's details stay and only missing ones come from the provider.

## Risks

- Provider texts can be in another language than the app, or poor. They only fill gaps.
- Images come from an address the provider names (http or https only), as the posters already do.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-446), this file.

## Test results

- `testDebugUnitTest`: 3127 tests, 0 failures (2026-12-21), new `XtreamEpisodeInfoLogicTest` with 8 tests; `assembleDebug` built.
- Emulator (Android TV, mock as Xtream, no TMDB key), 2026-12-21, same series on `dev` and on this branch: `dev` showed
  "Episode 1" with an empty tile; this branch showed "The Arrival", the Arabic title of episode 3, images, length and the
  description; episode 4 without a name stayed "Episode 4".
- Criterion 4 is covered by a unit test only (no TMDB key on the emulator).
- Real device and real provider: **not tested.**

## Status

Done on the emulator. Needs the maintainer's approval (protected area, visible change). Points 2 to 4 of issue #373 (actor
filmography, Arabic title matching) are not part of this task.
