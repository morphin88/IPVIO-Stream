# T-716 – Arrange the Live TV player buttons in a live view (plan)

## Goal

Buttons, order and position are chosen in the picture of the Live TV player instead of only in lists on a settings page.

## Proposal

- A full-screen page with the running picture and the real button row of the player.
- Left and Right choose a button. OK picks it up: Left and Right move it, Up hides it, OK puts it down. Hidden buttons stand in a second row above; OK shows them again.
- A row at the top: "Button position" (left, center, right), "Default", "Done". Back also finishes. Every step is stored at once, as on the settings page.
- Two ways in: player menu ("Arrange buttons", uses the running picture, no second connection) and Settings > Live TV & guide, where the last channel plays muted (`LivePreview`). Without a channel, or when it fails, a plain background is shown.
- The lists on the settings page stay.
- Buttons that a channel cannot offer (archive, quality) are shown here anyway, dimmed.
- Touch: tap instead of OK, the same steps; no dragging in the first version.

## Affected files

New `PlayerButtonEditor.kt` and `PlayerButtonEditLogic.kt` (steps, JVM tests); icon and name of each button move out of `PlayerScreen.kt` into one shared function, so that player and editor cannot differ; `PlayerMenuLogic.kt`, `PlayerButtonPrefs.kt`, `Dict*`. Storage: the existing keys `live2` and `align`.

## Risks

`PlayerScreen.kt` is protected; the shared function must not change the look of the row. Focus while a button is picked up needs a device test.

## Acceptance criteria

1. The player shows exactly what the editor showed. 2. Every button can be hidden and brought back with the remote alone. 3. Opened from the player, the channel keeps playing.

## Status

Approved by the maintainer and implemented on 2026-12-29 (branch `claude/sweet-cerf-t8bdx8`). Register entry B-1133, not device tested.
