# T-200 – Series with a year at the end of the title show no information (issue #218)

## Goal
"Tulsa King 2022" shows no poster and no description; the reporter has many such entries. The issue guesses that the year is not used for the TMDB lookup. No comments.

## Cause (read in `Meta.kt`, `MatchLogic.kt`)
`search` sends `MatchLogic.searchTitle(title)` as the query. That removes language tags and a country in brackets, **not a year at the end**. TMDB's search for "Tulsa King 2022" does not find "Tulsa King". For series the year was never sent (`!tv` only). The bracketed year "(2022)" is removed by the playlist parser already; a bare year at the end stays in the title. Confirmed by the code; the TMDB answer for this exact query is **not checked live** (no key here).

## Change
- `MatchLogic.trailingYear` (pure): "Name 2022", "Name (2022)", "Name - 2022" give (name, year); only 1900 to 2029 and only with text in front. `sameTitle` also accepts the name without the year.
- `Meta.basic`: only when the first search finds nothing, a second search runs with the name without the year (series: `first_air_date_year`, movie: `year`). Titles that end in a number on purpose ("Wonder Woman 1984", "Apollo 13", "Blade Runner 2049") are found by the first search as before.
- `search` got two optional parameters. Tests in `MatchLogicTest` (3), register B-194, CHANGELOG.

## Not changed
OMDb lookup (`withOmdbTitle` still sends the title with the year at the end), the displayed title, ids, the stored cache format.

## Risks
One extra search request per title that found nothing and ends in a year. A missing result is cached as before.

## Tests
JVM `MatchLogicTest`: not run (no Gradle). Device steps in B-194.

## Status
implemented, not compiled, not device tested.
