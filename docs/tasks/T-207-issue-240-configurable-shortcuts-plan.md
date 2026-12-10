# T-207 – Configurable remote shortcuts (issue #240): plan and decisions, no code

Status: plan with decisions (10 Dec 2026, the maintainer asked for decisions). No code changed. No comments on the issue. The player is protected (CLAUDE.md section 5), and a key behaviour change is visible (section 6).

## What exists (checked on `dev`)
- **A binding system already exists for the four colour keys** (`ColourKeyLogic.kt`, T-160c): 8 slots (press and hold per colour), 18 actions (last channel, continue watching, favourites, my list, history, guide, Live TV, movies, series, home, sports, mute, phone remote, surprise, one channel, categories, one category), stored in `ipvio_general` as `colour_keys` (so it is in the backup), edited in Settings > General and on the phone, run by `MainActivity` and `RemoteHub` from one place (`RemoteNav`).
- **Long press on OK in live TV = last channel** is hard-wired (T-173, #239, `LongOkLogic`, `PlayerScreen.kt`): fires on release after the threshold, only with nothing open. Implemented, **not device tested**.
- Digits, channel up/down, Menu, play/pause are hard-wired in `PlayerScreen.kt`.

So #240 is **not a new system**: it is "more triggers and more actions for the binding system that exists".

## Decisions for the questions of the issue
1. **Reuse, do not duplicate.** New triggers become more slots of the same binding list and use the same `Action` list, the same wire format and the same runner (`RemoteNav`), so the TV, the phone page and the backup need no second mechanism.
2. **First actions:** the 18 that exist. Player actions (toggle subtitles, next audio track, aspect ratio, sleep timer, playback speed, jump to live edge) come one by one in step 4; each needs access to the running player and is a player-core change.
3. **First triggers:** long press OK in live TV (the existing T-173 key), then long press on the number keys 1 to 9 (the remote has them, and long press is free there). **Not** double press on Back (it competes with leaving the player), **not** long press Up/Down (they repeat for zapping), **not** Menu/Info/Guide keys in the first version (Fire TV remotes lack them, availability **unverified** per device).
4. **Default for long press OK in live TV:** "Last channel" (what T-173 does now), so nothing changes for anyone who does not configure it. All other new slots start empty.
5. **Conflicts:** impossible by construction: one slot holds one action. A trigger that the system or the remote reserves (Home, long Home on Fire TV) is not offered. The same action in two slots is allowed.
6. **Context:** a binding only runs where its action applies and never while a menu, panel, dialog or the guide is open (the rule `LongOkLogic.armed` already encodes this for OK).
7. **Backup and phone:** yes, both, because the new slots live in the same stored string as `colour_keys` (append slots; an old string with 8 lines reads as before, "a missing slot is empty"). No new preference file or key is needed.
8. **Settings page:** the existing "Color keys" block becomes "Shortcuts" with one list of triggers (colours first, then "Long OK in Live TV", then the number keys), each with the same action picker. Texts need translations (CLAUDE.md section 16).

## Steps (each its own task, device test between)
1. Pure model: more slots in `ColourKeyLogic` (name stays for storage compatibility; trigger names added), default for "long OK in live" = last channel; tests: old 8-line strings read unchanged, new slots read and written, defaults. No UI.
2. Player: long OK reads its binding instead of calling `lastChannel()` directly (`LongOkLogic` untouched). Needs T-173 device tested first.
3. Settings and phone page: the list of triggers and the picker.
4. Long press on number keys, then further player actions, one per task.

## Why nothing is built in this pass
Step 2 changes the key handling that T-173 added today and nobody has tried on a device. A second change on top of an untested key path would make a failure hard to place. **Recommendation:** device-test T-173 (register B-164), then do steps 1 to 3 together.

## Risks
- Player key handling is shared by every overlay; a wrong branch changes the short press of OK.
- Long-press timing differs between remotes (Fire TV, Google TV, Mi Box).
- Which keys a Fire TV remote delivers to an app is **unverified** beyond the keys already used.

## Status
plan with decisions; no code.
