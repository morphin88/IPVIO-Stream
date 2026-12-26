# T-369 – Movie language versions by TMDB id in the database mode (issue #436)

## Goal

A movie that exists in several languages under different titles ("Movie X", "Film X") offers its other versions on the detail page (**Playback Options**, Source dropdown) in the database mode, as series and the memory mode do.

## Analysis (verified in code)

- Cause: `Sources.withLanguages` (database branch) reads `Catalog.sameTitle(item.mk)`, which uses `merge_key` (title + year) only. Different titles are never matched, so `movieAlts.size > 1` in `DetailScreen.kt` stays false and the button is hidden.
- The TMDB id exists for movies in the database: column `tmdb` and partial index `item_tmdb` (`CatalogLogic`), filled from the provider id (`CatalogWriter`). No schema or storage change is needed.
- Memory mode: `LangVersions.others` uses `idKey` (kind-independent `TitleKeyLogic.tmdbKeyOf`) and the index from `LangMergeLogic.versions`, so movies already match by id there (B-038). Only the database mode lacked it.
- Series in the database mode are not changed here.
- Regression: no earlier movie picker was found in `git log -S "cat.sameTitle"`; the database branch (T-108e) was written with the title key only. The earlier version of the memory mode did match by id.
- Overlaps, not touched: #437 (subtitle language picks the version), #427 / T-368 (search matching). Search still shows one entry per title (`SearchScreen.kt`); with this fix the other versions are reachable from the detail page.

## Affected files

`CatalogLogic.kt` (`TMDB_VERSIONS_SQL`), `Catalog.kt` (`sameTmdb`), `MovieSourcesLogic.kt` (`withTmdbRows`), `Playback.kt` (database branch of `withLanguages`), tests `MovieSourcesLogicTest`, `CatalogReadLogicTest`, `CatalogLogicTest`; docs: register B-418, TESTING T229, CHANGELOG.

## Acceptance criteria

See B-418.

## Risks

A wrong provider TMDB id would add a different movie as a language version (same risk as series and the memory mode). One extra indexed query on the detail page, background thread, only when the movie has an id. Hidden languages are filtered after the merge.

## Documentation needed

Done: B-418, T229, CHANGELOG.

## Test results

Not run: Gradle, JVM tests (not available here). Not device tested. Syntax not compiled.

## Status

Implemented on branch `fix/436-movie-language-versions`, waiting for build and device test.
