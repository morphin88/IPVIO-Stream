# T-706 Android picture-in-picture (issue #617)

## Goal

Press Home while something plays and it goes on in a small window.

## Decisions

- Home switch off by default; a menu entry in the player for using it once. Both only where `FEATURE_PICTURE_IN_PICTURE` exists and Android 8 or newer.
- Player change kept small: in the window the pause on `ON_PAUSE` is left out; `ON_STOP` pauses anything still playing, so the decoder release in the background stays as before.
- Never in the Kids profile, with adult content or a private category. Movies and series are looked up in the titles started last; a title that is not found gets no window.
- Back from the window stays in the player; closing it behaves like having pressed Home.
- Only the full player; not the dual view's second screen or trailers.

## Affected files

`PipLogic.kt`, `Pip.kt`, `DictT706.kt` (new); `AndroidManifest.xml`, `MainActivity.kt`, `PlayerScreen.kt`, `PlayerMenuLogic.kt`,
`Playback.kt` (key `pip_home`), `SettingsExtra.kt`, `SettingsReset.kt`, `Lang.kt`.

## Acceptance criteria

B-1116.

## Risks

Support differs per device, above all on Fire TV. Overlays (score, toasts) may show in the small window. Not tested on any device.

## Documentation

CHANGELOG, SETTINGS.md, BEHAVIOUR-REGISTER B-1116, TESTING T706, WEBSITE.md.

## Test results

`PipLogicTest` locally. Rest in CI. Not device tested.

## Status

Implemented; see the pull request. Device test needed before a release.
