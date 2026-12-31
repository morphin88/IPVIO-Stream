# T-506: Faster channel scrolling, player colour keys, phone subtitle search, one-screen remote

Status: built, **not device tested**. Requested by the maintainer after testing the redesign APK.

## Affected files

- `HeldKeyLogic.kt`, `LiveTab.kt`, `PlayerLive.kt`, `PlayerGuide.kt`
- `ColourKeyLogic.kt`, `RemoteNav.kt`, `PlayerScreen.kt`, `PlayerInfoLogic.kt` (new, removed with T-714), `DictT506.kt` (new), `Lang.kt`
- `RemoteHub.kt` (new phone calls `subs`, `subget`), `RemoteLogic.kt`

## Risks

- The player (protected area) got new hooks; playback itself is unchanged.
- The new phone calls use the same access code check as the others; API keys are not sent to the phone. `subs` is limited to about one search every 2 seconds.
- The cause of the slower channel list is read from the code (separate presses were slowed down there and not in the guide); not measured on a device.
- Translations are not checked by native speakers.

## Test results

See behaviour register B-783 to B-786.
