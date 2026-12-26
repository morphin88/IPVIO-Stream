# T-398 No glass, header, reload line, narrower sidebar (feedback task F2)

Status: implemented, checks run here, **not device tested**.

## Goal

Source: `docs/redesign/FEEDBACK-1.md`, task F2 (approved by the maintainer): no glass anywhere except the player (F12, F13), clock without a container, quick settings inside the icon group, the thin reload line back, sidebar without logo and narrower.

## Critique before the change

- Glass capsules (header icons, tabs, "Show all", clock) looked unlike the solid keys next to them.
- Two containers and a loose button at the top right.
- The logo took the top of the sidebar and, on the TV, 92 design pixels of every page.

## What changed

- `keyGlass` and the tokens `Glass`, `GlassStrong`, `KeyGlassTop`, `KeyGlassBottom`, `RadiusCapsuleKey` are removed. `Modifier.solidKey` carries tabs and "Show all". Other see-through pills (browse hint, label under a key, sports score card, buttons over a running trailer, switch keys on detail pages) are opaque. `DS.GlassLine` stays: it is a hairline colour, not glass.
- Header: one solid container; its surface is a sibling behind the buttons, so the name under the quick settings button is not clipped. Clock: plain text with `DS.TextShade`.
- Reload line: `ReloadLine` in `MainActivity` above every page.
- Sidebar: no logo, TV width 92 to 68 design pixels, open width follows the new paddings; touch bar is measured by the longest word, names take up to two lines.

## Why the reload line was missing

The code of the DEV state was still there (`HomeReloadBar`, compared with `origin/dev`: same place, only colours and easing differed). It was drawn inside the home screen only, below the page content in draw order, and stood still at 30 percent for sources without a size (Xtream logins), so it did not say how far the load was. The exact reason it was not seen on the device is **unverified**. It now lies above all pages and moves when the size is unknown.

## Limits

- A share is shown only where the server reports a size. A load of an Xtream login has none: the piece moves.
- With a size, downloading and reading are two runs of the line.

## Checks

- `testDebugUnitTest` and `assembleDebug`: passed.
- `behaviour-check`, `ui-check`, `focus-check`, `untranslated-check`, `protected-check`: see the final report in the session.
- Pictures (Roborazzi): TV at rest and with focus, Movies with tabs, reload line with and without size, weak device, phone landscape (English and Ukrainian), menu at the top and on the right with text. The player was not drawn (not changed).
- Audit and polish: no open finding.

## Device test steps

See B-398 and B-466 in `docs/BEHAVIOUR-REGISTER.md`.
