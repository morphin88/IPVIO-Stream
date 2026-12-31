# T-721 – Profile pictures

## Goal

Simple pictures for profiles, without downloads or a new library.

## Changes

- `ProfilePicLogic.kt` (new): twelve pictures made of a few shapes. `ProfilePicture.kt` (new): drawing and the window.
- `Profiles.kt`: key `pic_<id>` in `ipvio_profiles` (additive; missing = letter). `Header.kt`, `SettingsHub.kt`: show and choose. `DictT720.kt`: texts.

## Not changed

Names, ids, PIN and Kids rules of the profiles; live sync (names only, as before).

## Acceptance criteria

B-1127.

## Risks

The number of a picture is stored, so pictures are only appended.

## Documentation

CHANGELOG, BEHAVIOUR-REGISTER, TESTING, WEBSITE, FUNCTIONS, HOW-TO or PRIVACY.

## Test results

`ProfilePicLogicTest` locally, look of the pictures in a desktop browser. The rest in CI. Not device tested.

## Status

Implemented on the maintainer's request; device test open.
