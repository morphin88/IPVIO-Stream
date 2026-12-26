# T-510 – No "0 seasons" for a series that is not loaded yet

## Goal
A series whose episodes are not known yet shows no count, instead of "0 seasons" or "1 episode".

## Cause
The places that show the count had different checks: one knew Xtream and Stalker placeholders, one only Xtream, one none. None knew a series read from the playlist database, which comes without its episodes. An empty text still got its place in the info line.

## Changes
- `app/src/main/java/com/ipvio/stream/Models.kt`: one rule, `episodesKnown`.
- `app/src/main/java/com/ipvio/stream/Components.kt`, `app/src/main/java/com/ipvio/stream/HomeParts.kt`: use it; no empty part in the info line; the poster tile shows the year while the count is unknown.

## Not changed
Loading of the episodes, the counts of loaded series, texts.

## Acceptance criteria
1. No "0 seasons" and no placeholder count anywhere.
2. Loaded series are counted as before.

## Risks
Low: display only.

## Documentation
`CHANGELOG.md`, B-792 in `docs/BEHAVIOUR-REGISTER.md`.

## Test results
- Unit tests: 3,641 run, 0 failed (`EpisodesKnownTest`: 3 new).
- Emulator (Android TV, mock Xtream provider): searching a series showed "0 seasons" on its card and in the info line in `dev`, and no longer does.
- Not run: the poster tile on Home, a real TV.

## Status
Done in code.
