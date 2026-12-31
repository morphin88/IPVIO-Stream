# T-720 – Incognito mode

## Goal

A mode in which the app remembers nothing that is watched or searched.

## Changes

- `Incognito.kt`, `IncognitoLogic.kt` (new): the switch, in memory only.
- `Store.kt`: one check each in search history, history, resume log, resume points and episode progress.
- `PlayerMenuLogic.kt`, `PlayerScreen.kt`: menu row and badge; `ColourKeyLogic.kt`, `RemoteLogic.kt`, `RemoteNav.kt`: color key action `incognito` (additive).
- `SettingsHub.kt`, `Header.kt`, `MainActivity.kt`, `DictT720.kt`: switch, sign, end with the app, texts.

## Not changed

Stored data and formats, playback, favorites, marks set by hand, Trakt (read only).

## Acceptance criteria

B-1126.

## Risks

An older version that reads a backup with the action `incognito` leaves that key empty. The provider still sees what is played.

## Documentation

CHANGELOG, BEHAVIOUR-REGISTER, TESTING, WEBSITE, FUNCTIONS, HOW-TO or PRIVACY.

## Test results

`IncognitoLogicTest`, `ColourKeyLogicTest` locally. The rest in CI. Not device tested.

## Status

Implemented on the maintainer's request; device test open.
