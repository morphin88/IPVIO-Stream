# T-168: Interactive channel preview in the TV guide (issue #221)

**Status:** option B (guide first) approved by the maintainer and implemented (not compiled, not device tested). Earlier: analysed, plan only. Not implemented: a large player change (second live player inside the guide), a new setting and new texts (CLAUDE.md sections 5, 6 and 4). Needs the maintainer's approval and a choice of option.
**Issue:** #221, "Feature request: interactive channel preview in the TV guide (OK to preview, OK again for full screen)".
**Behaviour entries:** B entries for the guide exist (search `Guide` in `docs/BEHAVIOUR-REGISTER.md`); a new entry is needed for the preview.

## Goal

In the TV guide, OK on a channel plays it in a small preview window and the guide stays open. A second OK opens the channel full screen. A Live TV setting turns this on or off. Also in the Live TV channel list.

## Checked on origin/dev (a791ba3)

- Guide: `PlayerGuide.kt`, `Guide(...)` (line 106) is an overlay of the player. OK on a channel today starts that channel in full screen (the guide closes). No preview player exists in the guide.
- Playback: the player is `PlayerScreen.kt` (protected, 2045 lines) with its own ExoPlayer, live core in `PlayerLive.kt` and the reconnect logic. A preview needs a second playback surface.
- Multi-view exists (`MultiView.kt`, `DualView.kt`): several live tiles. This is the closest existing mechanism, but it is a separate screen and it runs several players at once.
- Memory: the app had out-of-memory black screens on 2 GB TV boxes (#209, T-157). A second decoder in the guide raises the memory need on the same weak devices.

## Affected files (if approved)

- `PlayerGuide.kt` (OK behaviour, preview state, window).
- `PlayerScreen.kt` / `PlayerLive.kt` (protected): a second surface and decoder, or a switch of the single decoder into a small window. Each needs its own plan.
- `LiveTab.kt` (channel list OK behaviour), `General.kt` (new setting key), `SettingsHub.kt` (switch), new texts in all 15 languages.
- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/PLAYER.md`.
- Tests: the preview state (which channel, full-screen decision) as pure logic in a new `*Logic.kt` with a JVM test.

## Options

**A: one decoder, switched.** The guide's OK starts the channel in the preview window using the existing single player (the window is a small area of the screen; the guide stays open). The second OK goes to full screen. One decoder, no extra memory. Needs a change of the protected player to keep the picture in a window and to stop the decoder when the guide closes. Largest risk to the player core.

**B: second light player for the preview.** A second ExoPlayer with a small surface, separate from the full-screen one. Simpler to add, but doubles the decoder on weak TV boxes, which is the cause of the #209 black screens. Not recommended on the weakest devices; could be off by default with the setting "Weak device" respected.

**C: no preview; keep the current OK behaviour and add a "Preview" action in the channel menu that opens the channel with the guide still open.** Smallest change, but it is not what the issue asks.

**Recommendation:** B only with a device-performance check (the existing "Weak device" mode disables it), or A after a separate player plan. Not in one step.

## Risks

- Player core (protected): playback, reconnect, catch-up and the live stream logic must not change.
- Memory on 2 GB TV boxes (#209).
- Focus handling in the guide (the guide has complex key handling, `PlayerGuide.kt`).
- Visible change for all Live TV users; setting default must be off.

## Decision (taken by the assistant on the maintainer's request "entscheide du")

- Option B: a second light preview player in the TV guide, only for the guide first. The Live TV channel list follows in a later task.
- Default off. Off also when the device is set to "Weak device" (`DevicePerf`), so the 2 GB boxes of #209 are not affected.
- No code before the maintainer approves the player plan (CLAUDE.md section 5 and 6). The next step is that plan.

## Open questions for the maintainer (answers to the decision above)

1. Approve option A (one decoder, needs a player plan), B (second player, off on weak devices) or C (menu action only)?
2. Should the setting be off by default? Proposal: yes.
3. Is the preview also wanted in the Live TV channel list (the issue asks for it)? Proposal: yes, after the guide works.

## Test steps for the maintainer (once implemented)

1. Settings > Live TV: the preview switch is off by default.
2. Turn it on. Open the TV guide, press OK on a channel: a preview plays, the guide stays open.
3. Press OK again: the channel opens full screen.
4. On a weak device (2 GB): the preview does not start, or the app keeps playing without a black screen.
5. Turn it off: OK starts the channel full screen as before.

## Documentation needed after a decision

- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/PLAYER.md`, translations (`docs/tasks/TRANSLATION-QUEUE.md`).

## Test results

- Checks run: code read on `origin/dev` (a791ba3). No build, no JVM test, no device test (no Android SDK or device here).

## Implementation (option B, the guide first)

- Found while implementing: `LivePreview.kt` (T-104) already is a light, muted second player (no audio track, 720p cap, small buffer, off on weak devices through `DevicePerf.reduceVisuals`, released on dispose, `LivePreviewHub.stopNow()` before the full player). It is reused: no new player code. `PlayerScreen.kt` is not changed.
- `PlayerGuide.kt`: the preview window is drawn behind the guide's dark layer, in its hole (where the running picture shows). `onPick` of a channel row asks `GuidePreviewLogic.onOk`; PREVIEW sets the channel, OPEN stops the preview and opens as before.
- `LivePreview.kt`: new parameter `startDelayMs` (default unchanged, 0 in the guide).
- `LiveTimeshift.kt` (`LiveSettings`): `guidePreview`, key `guide_preview` in `ipvio_livetv` (additive, default off). `SettingsHub.kt`: switch next to the genre switch. `SettingsReset.kt`: reset to off.
- `GuidePreviewLogic.kt` + `GuidePreviewLogicTest.kt` (5 tests, not run); `DictT168.kt` + `Lang.kt` (2 texts, 14 languages) + `DictT168Test.kt`.
- Not done: the Live TV channel list (open question 3: a later task); sound in the preview (the running channel keeps its sound; unmuting the preview would need a change of the running player's volume).
- Risks found: a second connection. Many providers allow one connection per login (that is why `LivePreviewHub.stopNow()` exists). With such a login the preview or the running channel can be cut off. The setting text says it needs a second connection. Memory: one extra decoder while the preview shows (off on weak devices, off by default).
