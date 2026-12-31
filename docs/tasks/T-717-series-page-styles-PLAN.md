# T-717 – Three layouts of the series page (plan)

## Goal

The user chooses the layout of the series page: the former one, one like TiviMate, or the current one.

## Layouts

1. **Current** (default, nothing changes after the update): title and buttons on the left, season keys and episodes on the right (T-380, T-402).
2. **Classic**, the page before T-380 (`docs/screenshots/details_series.jpg`): large title over the picture, below it the seasons as a list on the left and the episodes on the right. The one-column branch still exists in `DetailScreen.kt` for touch (`DetailTouchLogic.wideSeries` / `twoColumn`), so TV can use it again. Colours, keys and focus stay those of today's design system.
3. **Compact lists**, the arrangement as in TiviMate. The exact arrangement is **unverified**: the app is not open source and no picture of it is in the repository. A photo or screenshot of the maintainer is needed. Only the arrangement is taken over, no name, picture or icon (DESIGN.md 2.6).

## Proposal

- Setting "Series page" with the three layouts under Settings > "Design and color", with the preview used there. TV only; touch keeps its page.
- All functions stay in all layouts: resume, language, download, watched marks, sections of long seasons, jump to episode, season change with Right.
- The cinema view keeps the current layout (it embeds the same page, T-496).

## Affected files

`DetailTouchLogic.kt`, `DetailScreen.kt`, new `SeriesLayoutLogic.kt` (JVM tests), a new file for layout 3, `AppSettings` (new additive key `look_series`), `StudioPages.kt`, `Dict*`, `docs/DESIGN.md` (three allowed layouts).

## Order

Classic first (small), then layout 3 after the picture is there.

## Risks

Three layouts triple the device test of the series page. Focus chains (B-473, B-474, B-592 and others) must hold in each one.

## Implemented (2026-12-29)

The maintainer sent a photo of layout 3: info on top, one season as a row of episode cards below, Up and Down change the season. Changes to the plan: the names are "Two columns", "Classic", "Episode cards"; the setting is under Settings > View (it is about arrangement, not colour); the cinema view opens a series as a full page with the last two, otherwise the choice would hardly be seen. Files: `SeriesLayoutLogic.kt`, `EpisodeCard.kt`, `DictT717.kt` (new), `DetailScreen.kt`, `BrowseScreen.kt`, `Store.kt` (key `look_series`), `StudioPages.kt`, `StudioValues.kt`, backup, reset and sync lists.

## Test results

`SeriesLayoutLogicTest` locally. The rest in CI. Not device tested.

## Status

Implemented; device test open (B-1128).
