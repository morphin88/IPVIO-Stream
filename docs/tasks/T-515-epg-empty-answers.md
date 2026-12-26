# T-515 – Programme guide: remember empty answers, share running queries

## Goal
Channels without programme data no longer cause a new query each time they are shown.

## Cause (performance audit, checked on `dev`)
`Epg.nowFresh` and `EpgFull.getFresh` cached only answers with shows.

## Changes
`EpgRequestLogic`: an answer without shows is remembered for 2 minutes per address (a failed query is not remembered); queries for the same
address that run at the same time are one. The loaded XMLTV is still read before every query, so new data shows at once. `trim()`
(playlist change, manual assignment, memory) forgets the empty answers.

## Not changed
Positive caching, parsing, XMLTV loading, the limit of 6 queries at a time.

## Risks
A provider that fills an empty guide shows it up to 2 minutes later.

## Documentation
`CHANGELOG.md`, B-797.

## Test results
Gradle unit tests and debug build (see the commit). Not run: device, a real provider.

## Status
Done in code, not device tested.
