# T-363 – Search on a Stalker portal: "the" + text, and a note on the portal look-up

## Goal

On a Stalker list, the search looks titles up on the portal after typing stops (T-356), but:
1. Nothing on screen showed that this look-up was running, so the hits looked final while more titles were still on the way (seen on an NVIDIA Shield: "predat" grew from 40 to 49 hits after 11 to 14 seconds).
2. The portal ignores `search=` and only pages by name, so only names that start with the text were found: "altrui" never found "The Altruists".
3. When the request budget ran out, the text stayed marked as searched for the session and was never looked up again.

## Changes

- `StalkerFindLogic.kt`: `portalTexts` (text, plus "the " + text), `Phase`, `note` (the German keys of the note), `SEARCH_RETRIES`, `afterUnfinished`, `RequestBudget.fullIn`.
- `StalkerFind.kt`: `search` looks up every text category by category (the second text reuses the cached first and last page), returns a `SearchResult` (phase, titles added), calls `onStart` before the first request, and lets an unfinished text run again; `searchFreeInMs`.
- `SearchScreen.kt`: keeps the result per text, shows the note after the hit count on the same line (one line, so the keyboard never moves), and retries an unfinished look-up up to twice once the budget is free, inside `LaunchedEffect(q)` (a new text or leaving the screen cancels it).
- `DictT363.kt`, `Lang.kt`: the six texts in all 16 languages.
- `SearchPortalNoteTest.kt`: JVM tests.

## Not changed

- `StalkerApi.kt` (playlist source, protected): `findTitle` is called per category instead of being changed.
- The request budget (60 per 2 minutes) and the detail-page look-up (B-407).
- Xtream and M3U lists; SharedPreferences, file names, backup keys.

## Acceptance criteria

1. "cage" on the replica mock finds the series "The Cage", which is not loaded at start.
2. While the portal look-up runs, the hit count line ends with "Searching the portal too …".
3. When the budget runs out, the line says "Portal search continues shortly …" and the look-up runs again by itself once the budget is free, at most twice.
4. After the look-up, the line says "Portal searched", "1 more title from the portal" or "{0} more titles from the portal"; after the last retry without finishing, "Portal search not finished – try again in a minute".
5. No more than 60 portal requests in any 2 minutes for search.
6. Lists without a Stalker source show no note.

## Risks

- Looking up two texts costs more requests per search; the budget is unchanged, so a search may take a retry (about 2 minutes) to cover every category on a big portal.
- Titles found on the portal are listed after the loaded hits (T-358 order), so a better match can sit at the end of a row (follow-up).
- Only "the" is tried; "a", "an" and non-English articles are not.
- Known limit (review, not fixed here): when a portal page request fails (network error, HTTP 429), `StalkerApi.findTitle` leaves that category out without counting it, so the note can say "Portal searched" although one category was not looked at, and the text counts as searched for the session (as in T-356). Fixing it needs a change in `StalkerApi.kt` (protected playlist source).

## Documentation

- `docs/BEHAVIOUR-REGISTER.md`: B-412; marker of B-407 updated (the search call has a third argument).
- `docs/FEATURES.md`: Stalker row.
- `CHANGELOG.md`: Unreleased.

## Test results

- JVM: `SearchPortalNoteTest` (16 tests) and `StalkerFindLogicTest` (29) green; full suite: see the PR.
- Emulator (Android TV, replica mock, 2026-12-20): "cage" showed "Searching the portal too …" after 2 s, "Portal search continues shortly …" after 10 s (budget used up in "ENGLISH | TV SHOWS", 1,133 pages), ran again at 135 s and found "The Cage" (15 to 16 hits), finished at 263 s with "1 more title from the portal" (102 portal requests in 4.4 minutes).
- Emulator: "harb" reached "Portal search continues shortly …" after 17 s; leaving Search for Home during the wait: no retry within 150 s (one request after leaving was the running look-up's last page).
- Full JVM suite: 2,849 tests, 0 failures, 2 skipped. Behaviour check: 1,264 markers, 0 missing.
- Not run: typing a new text during the wait, an Xtream list, a real device, a real portal.

## Status

Implemented, in review.
