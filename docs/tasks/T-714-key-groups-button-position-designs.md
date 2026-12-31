# T-714 – Color key groups, technical window by key, button position, colour designs

## Goal

Wishes of the maintainer before the device test: assignable actions sorted by topic, the technical window as a popup and as a staying window, a choice where the Live TV player buttons stand, about 15 designs that only change colours.

## Changes

- `ColourKeyLogic.kt`: `GROUPS`, new action `pinfostay` (additive, stored ids unchanged), `INFO_POPUP_MS`.
- `RemoteLogic.kt`: the phone page shows the groups.
- `PlayerScreen.kt`: both actions show the existing technical window; position of the button row. `PlayerInfoLogic.kt` (one-line text) is no longer used and removed with its test.
- `PlayerButtonsLogic.kt`, `PlayerButtonPrefs.kt`: new key `align` in `ipvio_playerbtns` (additive; missing = left).
- `Look.kt`: 8 colour designs and 4 backgrounds, appended. `DictT714.kt`: texts.

## Not changed

Stored key bindings, routes of the phone page, movie player, complete designs, existing numbers of colours and backgrounds.

## Acceptance criteria

B-1124, B-1125, B-710.

## Risks

An older app version that reads a backup with `pinfostay` leaves that key empty. A backup with a new background falls back to the last one it knows.

## Documentation

CHANGELOG, BEHAVIOUR-REGISTER, TESTING, WEBSITE, FUNCTIONS, HOW-TO, DESIGN.

## Test results

Local: `ColourKeyLogicTest` and `PlayerButtonsLogicTest` (22 OK), phone page in a desktop browser with test data. The rest in CI. Not device tested.

## Status

Implemented on the maintainer's request; device test open.
