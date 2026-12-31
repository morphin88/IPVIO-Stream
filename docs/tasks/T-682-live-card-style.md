# T-682 Live TV: card style "Colored" or "Normal" (issue #582)

## Goal

A setting that switches the channel cards of Live TV between colored and plain cards. Default "Normal" (maintainer decision).
"Colored" restores the colour per channel on the cards only: no animation, no full-screen layer (that stays removed, T-635).

## How it looked before

The first version of `LiveCard` (commit 8574d013) painted the logo field with `linearGradient(colorFor(item) 80 %, Surf2)`.
The redesign (T-400) replaced it with a faint surface. The same colours are still used under poster and landscape cards.

## Affected files

`LiveTimeshift.kt` (key `card_colors` in `ipvio_livetv`), `Components.kt` (`LiveCard`), `KeyLook.kt` (`LogoPlate`),
`LiveTab.kt`, `QuickPanelLogic.kt`, `QuickPages.kt`, `SettingsHub.kt`, `SettingsReset.kt`, `BackupCheckLogic.kt`, `Lang.kt`,
`DictT682.kt`, tests.

## Scope

Only the cards of the Live TV start page. The global search and the channel cards of the home screen are unchanged.

## Acceptance criteria

See B-1060.

## Risks

- Scrolling speed on a Fire TV Stick is not measured. The gradient is still and only on the visible cards.
- Translations are not checked by native speakers.

## Documentation

CHANGELOG, DESIGN.md section 7, BEHAVIOUR-REGISTER B-1060, TESTING T620, WEBSITE.md.

## Test results

Static scripts only (see the pull request). Unit tests run in CI. Not device tested.

## Status

Implemented; waiting for review and device test.
