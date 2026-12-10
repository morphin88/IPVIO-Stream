# T-198 – Fixed start channel for Live TV (issue #210)

## Goal
Issue #210: besides "start on the last channel", the user can choose one channel that always plays at start, however the app was closed. The maintainer answered on 3 Dec 2026 "Will implement this".

## Design (smallest change)
- No new switch: choosing a channel is the decision to start on it, so it plays at every start, whatever "Play last channel at start" (`General.resumeLive`) says (decision of 10 Dec 2026; first version tied it to the switch). Without a choice nothing changes.
- Choose and clear: channel menu (menu key or hold OK): "Als Startsender festlegen" / "Startsender entfernen". Settings > General shows the chosen channel and a button to remove it.
- A chosen channel that is gone from the list is ignored; the last channel logic runs as before.

## Changes
- `StartChannelLogic.kt` (new, pure): `target`, `toggle`.
- `General.kt`: `startChannel` and `setStartChannel`; new key `start_channel` in the existing general settings file (additive; no key renamed; the file is part of the backup as before).
- `MainActivity.kt`: the start block uses the chosen channel first (only with `resumeLive` on and nothing playing).
- `LiveTab.kt` (`ChannelMenu`): the menu entry. `SettingsHub.kt`: the line with the chosen channel and its button.
- Test `StartChannelLogicTest`; register B-192; CHANGELOG.

## Not changed
`resumeVod` and the last-channel logic, the sidebar start page, protected preference names. The chosen channel is stored by item id; a provider that changes ids loses the choice (the last channel is then used).

## Texts not translated yet
New German keys: "Als Startsender festlegen", "Startsender entfernen", "Startsender: {0}", "Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.", "Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.". They show in German in the other languages until `.claude/scripts/pre-release-check.py` section 2 is worked through (translation queue); they must be translated before a release (CLAUDE.md section 16).

## Risks
- Autostart on a fixed channel is a visible change only for users who choose one.
- A start channel whose stream is dead shows the usual error at start.
- Not compiled; the Compose parts (menu, settings) are device-only.

## Tests
JVM: `StartChannelLogicTest` (3 tests), not run (no Gradle). Device steps in B-192.

## Status
implemented, not compiled, not device tested.

## Decision of 10 Dec 2026 (two versions of #210)
Two implementations existed: `claude/issue-210` (T-164, B-156: a "Startkanal" row in Settings with a popup list of **all** live channels) and this task (menu entry on the channel, a line in Settings to remove it). The maintainer asked for a decision; taken:
- **This version (T-198) is the one to merge.** Reasons: (1) the popup of T-164 lists every live channel in one `SelectRow`; with a list of 20,000 channels (seen in the #104 report: 22,369 live) that is a very long popup, built from the whole channel list, on a TV remote. Choosing the channel while watching it (menu key or hold OK) needs no list at all. (2) Same stored key (`start_channel` in `ipvio_general`, already in the backup), so both versions are data-compatible; nothing is lost either way.
- **Taken over from T-164:** the semantics. The chosen channel wins whenever it is set and still exists, independent of "Play last channel at start" (T-164 decision 3). A gone channel falls back to the old rules.
- **Not taken over:** the Settings picker row and its pure logic names (`pick`, `optionIndex`). If a settings picker is wanted later, it can reuse `StartChannelLogic.target` and `General.startChannel`.
- `claude/issue-210` should **not** be merged as it is (same file names `StartChannelLogic.kt` and `StartChannelLogicTest.kt` would clash and the two Settings rows would double). Nothing was deleted or changed on that branch.
