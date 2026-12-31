# T-711 Live playing field in the Sports Hub (issue #624)

## Goal

Show where the ball is during a live American football game.

## Decisions

- Data: `competitions[0].situation` of the scoreboard the hub already polls; no new requests, no key.
- Position from `possessionText` ("KC 35"), which does not depend on how `yardLine` counts.
- Football only (NFL, college). Other sports left open.
- Delayed by the score window's delay; has its own switch since T-713 ("Hide results" only covers finished games and never hid it).

## Affected files

`PlayingFieldLogic.kt`, `SportField.kt`, `DictT711.kt` (new); `SportData.kt`, `SportMatch.kt`, `Lang.kt`.

## Acceptance criteria

B-1121.

## Risks

The ESPN interface is not official. Field names were not checked against a live answer in this session; if they differ, no field is shown.

## Documentation

CHANGELOG, BEHAVIOUR-REGISTER B-1121, TESTING T711, WEBSITE.md.

## Test results

`PlayingFieldLogicTest` locally. Rest in CI. Not device tested.

## Status

Implemented; see the pull request.
