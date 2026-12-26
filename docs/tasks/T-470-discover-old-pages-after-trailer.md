# T-470: Old pages stay on the screen after a trailer in Discover

Status: implemented, checks run here, **not device tested**.

## Goal

Reported from the TV: after playing a trailer in Discover, Back leaves the earlier pages on the screen (results and two questions at once), and further Back ends in a crash.

## Cause (old pages)

`MainActivity` removes the window background after the first frames (T-296). The root leaves its fill out while `BillboardCover.covers` says the large picture covers it. That field was not a Compose state, so a root that had skipped its fill was not drawn again when the picture left a page that sits in its own layer (`screenEnter`). The trailer makes the root draw once while the picture is there, which arms the fault. With no window background, unpainted places keep older frames.

## Changes

- `BillboardCover.covers` and the picture's bounds are Compose states.
- A start page that is kept hidden no longer reports that it covers the screen (`onScreen`).
- `TrailerPreview`: `onRenderProcessGone` closes the trailer instead of letting the system end the app.
- `CrashFramesLogic`: "Last crash" keeps library lines when the trace has none of the app.

## Acceptance criteria

- No two pages at once after a trailer in Discover, stopped by button or by Back.
- No crash on the way back to "Let's go".

## Risks

- The root is now drawn again once when a large picture appears or goes. Not measured on a device; it is one draw per change, not per frame.

## Test results

- Before the fix, in the picture tool with the real `screenEnter` layer: the root kept its fill left out on all four questions and on "Let's go" after a trailer. After the fix it is drawn again.
- `BillboardCoverTest` fails without the fix and passes with it. `testDebugUnitTest` 3366 tests, 0 failures, 2 skipped. `assembleDebug` passes.
- The crash was **not reproduced** (Robolectric, the WebView is a stand-in).
- Detail pages and cinema view paint their own full background; they were checked in the code only, as was the start page.
- **Not run:** any device.

## Device test steps

1. Discover, four questions, "Trailer", "Stop trailer", Back until "Let's go". Each page stands alone; no crash.
2. The same, stopping the trailer with Back.
3. After a trailer open Settings, Search, Home from the sidebar.
4. Start page: wait for the trailer, open details and a cast member, Back twice.
5. If it still crashes: Settings > Diagnostics, note "Last crash".
