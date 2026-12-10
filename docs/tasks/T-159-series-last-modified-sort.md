# T-159: "Last modified" sort for TV shows

Status: implemented, unit tests pass locally, sort confirmed on an Android TV device with a get.php Xtream list (1.5.5 build).

Split from T-151 (TV guide fixes, separate pull request), so each change can be reviewed and reverted on its own.

## Goal

TV shows can be sorted by the provider's "last modified" date, so series with new episodes come first.

## Affected files

| File | Reason |
|---|---|
| `SeriesModLogic.kt` (new) | Pure logic: file format, keys, name matching, sort order |
| `SeriesMod.kt` (new) | Stores `last_modified` per playlist (`smod_<playlistKey>.tsv` in the app files) |
| `XtreamLogic.kt`, `XtreamApi.kt` | `last_modified` of `get_series`; series list by name for get.php lists |
| `PlaylistStore.kt` | Saves the values after an API download; fetches them in the background after a get.php download |
| `BrowseScreen.kt` | Sort "Last modified" (appended as index 9, TV shows only); database-mode pass key |
| `BrowseDb.kt`, `BrowseDbLogic.kt` | Database mode: the pass for this sort starts from the "recently added" order |
| `DictLastMod.kt` (new), `Lang.kt` | The new text in all 15 languages (drafted, not reviewed by native speakers) |
| `docs/BEHAVIOUR-REGISTER.md` | Entry B-149 |

## Acceptance criteria

- TV shows > Sort > "Last modified" lists series with new episodes first; movies do not offer it.
- Series without a date keep the "recently added" order after the dated ones.
- Stored sort settings (`browse_sort`) and the fixed sort indexes of Home and Search keep their meaning (the new sort is
  appended, no index moves).
- Works in database mode (T-108) as well as with the in-memory lists.

## Risks

- get.php playlists: series are matched by name to the API's series list; titles that differ from the API name stay
  without a date and keep the "recently added" order.
- The new file `smod_<playlistKey>.tsv` is not part of the backup (it is rebuilt at the next playlist load). No existing
  file, key or backup format changes.
- One extra `get_series` request after a get.php download (background, failures ignored).

## Tests

- `SeriesModLogicTest` (11 tests), `DictLastModTest` (2 tests). Full unit test run: see the pull request.
- `.claude/scripts/behaviour-check.sh`: all markers present.
- Manual on TV: see the test steps of B-149 in `docs/BEHAVIOUR-REGISTER.md`.
