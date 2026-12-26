# T-402: Series page after the first device test (feedback F6)

Status: implemented, checks run here, **not device tested**.

## Goal

`docs/redesign/FEEDBACK-1.md`, task F6 (approved by the maintainer): one button row, one download button, no framed picture,
"Watch now" on the next-episode card, black season buttons, a small jump field, a key hint in the corner, a growing episode
row, new cast and similar titles.

## Layout (impeccable critique and layout, done in the same session)

- Before: info, buttons, cast and similar titles were squeezed into the left half; two button rows; a second copy of the picture.
- Chosen: the first screen holds info (left) and seasons and episodes (right) and ends above "Cast", whose heading and tiles
  already show at the bottom edge. Cast and similar titles are list items below, over the whole width, the same parts as on
  the movie page.

## Decisions

- **Left and Right:** Right already led to the next section and season. Left led to the season buttons. It now also goes back
  one season, but only on the first episode of a season (where Right lands); everywhere else the way to the season buttons
  stays as it was (`EpisodeNavLogic.left`).
- **Pick season** lists all seasons; one press downloads that season (before: only "download the shown season").
- The trailer button "Stop trailer" / "Resume trailer" stays in the row (existing behaviour).
- Series buttons are 42 design pixels high on TV (before 46), so that all of them fit at the default display size.
- Coming back up from the cast returns to the episode that had the cursor.
- The movie page keeps its wrapping button row; only its cast changed.

## Changes

`DetailScreen.kt`, `CastUi.kt`, `DownloadUi.kt`, `KeyLook.kt` (`KeyRow`, position of the button name), `Lang.kt`; new
`EpisodeNavLogic.kt`, `KeyRowLogic.kt` (with tests), `DictT402.kt` (4 texts, 16 languages, not checked by native speakers).
Picture tool: `shots.sh` turns TMDB on in the throwaway copy; `DetailShotTest.kt.txt` has series, menu, jump, below, big-text
and phone pictures.

## Test results

- `testDebugUnitTest` (3309 tests, 0 failures, 2 skipped), `assembleDebug`, `behaviour-check` (0 missing), `ui-check`,
  `focus-check`, `untranslated-check`: passed.
- `protected-check` against `origin/dev`: one finding from an earlier task (`ipvio_smartcat`), nothing from this one;
  `english-check`: only translation keys of earlier tasks.
- Pictures (Robolectric, invented data): at rest, button with name, grown episode, episode without description, season
  buttons, jump field and jump, download menu and season window, cast and similar titles with focus, one and nine seasons,
  weak device, 130 % display size, phone in landscape, movie page.
- **Not run:** remote, touch, on-screen keyboard, real downloads, trailer on this page, scrolling speed with a held key.

## Device test steps

B-473, B-474, B-107 in `docs/BEHAVIOUR-REGISTER.md`.
