# T-509 – Search: exact titles before similar ones

## Goal
A title that the search finds on the Stalker portal stands first when its name contains the typed text.

## Cause
With fewer than 3 exact hits the search adds up to 40 titles with typos. In database mode the hits of the database, typo matches included, were put before the titles found later on the portal, so the exact title could be hit 41.

## Changes
- `app/src/main/java/com/ipvio/stream/SearchLogic.kt`: `SearchIndex.exactFirst`.
- `app/src/main/java/com/ipvio/stream/SearchScreen.kt`: used where both lists are put together.

## Not changed
What the search finds, the number of typo matches, the order inside each group, live channels.

## Acceptance criteria
1. Titles containing the text come before typo matches, wherever they were found.
2. A result without typo matches is unchanged.

## Risks
Low: only the order of the results.

## Documentation
`CHANGELOG.md`, B-791 in `docs/BEHAVIOUR-REGISTER.md`.

## Test results
- Unit tests: 3,642 run, 0 failed (`SearchExactFirstTest`: 4 new).
- Emulator (Android TV, mock Stalker portal): "crimson skye" with "Crimson Sky" in the loaded list and "Crimson Skye" only on the portal. `dev`: only similar titles in view, also after the portal search ended. With this change "Crimson Skye" is the first movie.
- Not run: a real TV.

## Status
Done in code.
