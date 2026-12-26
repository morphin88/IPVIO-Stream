# T-631 Hide the episode pictures of a series

Issue #513. Decided by the maintainer on 25 December 2026 for release 1.6.

## Goal
One button on the series page replaces the episode pictures of **that** series with a plain black surface; pressing it again shows
them again. Per series, no global setting. Titles and descriptions stay visible. Remembered per series and profile, kept over a
restart and by backup and restore.

## Affected files
- `EpisodePicturesLogic.kt` (new): stored key and value, button label.
- `Variants.kt`: `EpisodePicturesPref`.
- `DetailScreen.kt`: the button; `EpisodeRow` and `NextUpCard` draw black instead of the picture (it is not loaded).
- `DetailButtonLogic.kt`: slot `EPISODE_PICTURES`, a black title button after "Trailer".
- `AppIcons.kt`: icon `PictureOff` (the eye already means "Watched").
- `DictT631.kt` (new), `Lang.kt`: two texts in all languages, not checked by native speakers.

## Decisions
- **Storage:** key `nopics:<series id>` with the text `1` in `ipvio_variants` of the profile; removed when the pictures are shown
  again. That file is already part of profiles, backup (category "Settings") and sync, so no list and no format changes.
- **Black also where an episode has no picture:** the placeholder with the episode number turns black too; the number is in the title.
- Marks on the picture (watched, progress, length, play) stay.

## Other places (not changed)
The series page is the only place found that shows episode pictures (`EpMeta.still`, filled from TMDB or the provider). Home
"Continue watching", the player and the download list show none.

## Risks and limits
- The choice belongs to the series id. Another language version of a series is its own entry and has its own choice; "Combine
  seasons" changes series ids, as for favorites and history.
- A restore without the category "Settings" does not bring the choice back.
- The series picture in the background and the description of an episode can still give something away.

## Acceptance criteria
The test steps of B-946 pass.

## Documentation
CHANGELOG, B-946, TESTING T501, WEBSITE.md, DESIGN.md (list of the title buttons).

## Test results (25 December 2026)
- `testDebugUnitTest assembleDebug`: 4,642 tests, 0 failed, 3 skipped; debug build ok.
- behaviour, ui, focus, untranslated, english and protected checks (against `origin/dev`): no finding.
- Screenshot harness (Robolectric, not a device): TV series page, one press hides, label changes, cursor stays; two presses show the
  pictures again; phone page with hidden pictures. Cinema view not rendered (same code as the series page).
- Not device tested.

## Status
Done in code on branch `claude/t631-hide-episode-pictures`.
