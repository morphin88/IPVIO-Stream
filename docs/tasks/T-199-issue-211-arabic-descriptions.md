# T-199 – Arabic descriptions from TMDB (issue #211)

## Goal
The reporter has Arabic as app language and a TMDB key; most movie and series descriptions are English. Request: prefer Arabic (ar-SA) when it exists, for movies and series. One comment: none besides the issue; two screenshots (not readable here).

## What the code did (checked)
- `Lang.tmdb()` already maps `ar` to `ar-SA`; the detail request is `language=ar-SA` (`Meta.kt`). So the request itself matches the wish.
- When the answer has no text, the app fetched the English text as a fallback (`Meta.kt`). This is the English the reporter sees.
- TMDB keeps texts per language **and region**. A request for `ar-SA` returns an empty text when only another region of Arabic (for example `ar-AE`, `ar-EG`) has one. That the reporter's titles are in that situation is **unverified** (no live request possible here: no TMDB key; the screenshots are unreadable). The web search of 10 Dec 2026 only found anecdotal forum threads that regional codes are not used as fallback for each other.

## Change
- `TranslationPickLogic.kt` (new, pure): `overview(json, lang, region)`: from TMDB's `translations` answer, the text of the exact region if it has one, otherwise the first text of any region of the language.
- `Meta.kt` (`extended`): when the overview is empty and the app language is not English, one more request `…/{movie|tv}/{id}/translations`; the English fallback only follows if that gives nothing. One extra request per title, only in the case that showed English before.
- Test `TranslationPickLogicTest` (4), register B-193, CHANGELOG.

## Not changed
- The language of the first request, the cache keys, posters, trailers, episode descriptions (`Meta.kt` season fallback), titles and the genres.
- Titles opened before the update keep their stored text (`MetaFreshLogic`: stored with the same app language counts as fresh), so the change shows for new titles or after the stored data is refreshed. Not verified how long the stored data lives.

## Risks
- The `translations` endpoint name and answer shape are from memory of the TMDB API (`/3/movie/{id}/translations` with `translations[].iso_639_1`, `iso_3166_1`, `data.overview`); **not checked live**. If the shape differs, the pick returns nothing and the English fallback runs as before: no worse than today.
- Another region's text can use local words (Egyptian or Emirati wording); it is still Arabic and better than English for this reporter, but a region choice setting is not offered.
- An additional request per title may count against the TMDB rate limit when many titles lack text.

## Tests
JVM `TranslationPickLogicTest`: not run (no Gradle). Device steps in B-193.

## Status
implemented, not compiled, not device tested. #211 stays open until the reporter tries it.
