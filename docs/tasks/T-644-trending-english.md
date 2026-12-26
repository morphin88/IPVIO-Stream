# T-644: trending titles are also found under their English name

## Goal

"Popular movies", "Popular series" and "Top 10 today" show the week's trending titles of TMDB that the playlist has, compared by name. The
app asked TMDB for the German titles; each answer also holds the original title. A Korean or Spanish film that the provider lists under its
English name matched neither.

## Changes

- `TrendingLogic.kt`: `requests()`, the list of requests: movies and series, three pages, German and English.
- `Trending.kt`: uses that list; the result is stored only when all requests answered, as before.
- `TrendingLogicTest.kt`: one test.

## Not changed

The stored file and its format, how often it is fetched, how names are compared.

## Acceptance criteria

- [x] Both languages are requested for every page and kind (JVM test)
- [ ] A film with an English name only is in the row (needs a real TMDB key; B-969)

## Risks

- 12 small requests instead of 6, at most once per start and only when the stored list is older than 6 hours.
- Names are compared without the year. More names mean slightly more chances that an older film of the same name is shown.
- A list already stored has no English names until its next refresh; that one is used from the following start on.

## Documentation

`CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md` (B-969), `docs/TESTING.md` (T519).

## Test results

- 4,780 JVM tests, 0 failed. Debug build ok. Lint: the 17 existing errors.
- Not tested with real answers of TMDB, nor on a device.

## Status

Implemented; waits for review.
