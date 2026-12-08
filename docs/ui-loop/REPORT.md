# UI loop report: redesign rounds 1 to 7

Status: **partial run.** Local only: no branch, no commit, no push, no build. Changes are in the working tree of `claude/redesign` in this folder.

## Done (queue items, this run)

| ID | Decision | Files changed |
|---|---|---|
| E2 | Marker parser rewritten with `grep` and `sed`; a note after the path is allowed. 246 markers, 0 missing | `.claude/scripts/behaviour-check.sh` |
| A1, B4 | Switch rows are pills (`DS.RadiusPillPercent`) | `app/src/main/java/com/ipvio/stream/SettingsHub.kt` |
| A12, C26 | Selection rows are pills | `SettingsHub.kt` |
| A3 | Poster and landscape cards scale 1.04 on focus (was 1.07); white 4 dp frame and 6 dp radius were already there | `app/src/main/java/com/ipvio/stream/HomeParts.kt` |
| B1 | Checked: shared focus tokens are white. No change; per-screen accent focus not audited | none |
| B3 | Checked: `PillButton` is a pill with white focus. No change | none |
| B10 | Checked: sidebar unchanged | none |
| C10 | Checked: T-140 already shows one total count | none |
| D5 | Mockup pages stay as working material | none |
| E8 | T-145 task file updated | `docs/tasks/T-145-listbutton-focus-ink-radius.md` |

Also in this run (from the earlier step 1, see CHANGELOG): `ListButton` and mode tabs pill, `danger` outline on `ConfirmPill`, load-error icon on the home screen (`B-102`).

Register and CHANGELOG lines: `docs/BEHAVIOUR-REGISTER.md` B-102 and B-103; `CHANGELOG.md` under Unreleased.

## Deferred (with reason)

- **D1** `docs/DESIGN.md`: only the maintainer edits this file (CLAUDE.md section 13).
- **D4** Inter Light: needs a font file, approval and network. Not loaded.
- **B12, C37** Player parts (`PlayerScreen.kt`, technical info, time line): protected (CLAUDE.md section 5). Needs its own plan.

## Open (not started in this run)

About 60 items remain `open` in `QUEUE.md`. They were not started because each one needs component work, a new token or a design decision in code, and nothing here can be compiled. Groups:
- Marks and badges: A5, A10, C2, C4, C14, C20 (outline marks, `Badge`).
- Checkboxes and multi select: A9, C12, C13.
- Locked content: A11, C11.
- Error states on all screens (C6 only on the home screen).
- Settings and forms: C25, C27, C28, C18, C19, C21, C22.
- Sport and player-adjacent screens: C31 to C34, C38 (dialog token check).
- Small text sweep B13 and C30 (one screen per commit).
- Components that need a new piece: A6 (grouped header buttons), A7 (time bubble, player: protected), B5, B6, B8, B9 (dialog and page title tokens), B11.

## Decisions taken in this run

1. Queue names the token `DS.RadiusPill`; the code has `DS.RadiusPillPercent`. Used the existing token.
2. Poster focus: kept the existing white 4 dp frame and changed only the scale to 1.04, as the queue asks.
3. Checked, not changed: B1, B3, B10, C10 (see table).

## Checks run (this state)

- `behaviour-check.sh`: 246 markers, 0 missing (exit 0).
- `ui-check.sh`: 69 raw colours, 3 raw radii, 0 entries over or below baseline.
- `english-check.sh`: 37 lines reported, all existing German translation keys and existing code. This check lists every match in the changed files; I did not verify that none is new.
- `protected-check.sh HEAD`: no change in protected identifiers.
- Not run: any build, Gradle, unit tests, device tests.

## Device tests recommended (you, at the end)

- Settings: switch rows and selection rows are pills; focus white.
- Home: poster and landscape rows; focused card grows slightly (1.04).
- Add playlist (TV): pills and danger outline (see B-102).
- Settings > delete a playlist or reset: red outline, second press confirms.
- Home with a wrong playlist address: warning icon above the error text.

## Batch 2 (same run)

| ID | Decision | Files changed |
|---|---|---|
| C14 | "Neue Folge" badge outline only (no filled background); register B-104 | `app/src/main/java/com/ipvio/stream/HomeParts.kt` |
| A4 | Section header already 26 sp bold. Font stays the user's font setting (Outfit default); no fixed family was added | none |

Decision: the font is a user setting (`General.FONTS`), so the queue's "Outfit" is read as "the title font of the setting", not as a fixed family.

## Batch 3 (same run): checked, no code change

- C31 sport alert: already a glass pill at the bottom.
- C33 sport table: already striped rows.

## Deferred (added in batch 3)

- C32 match card as glass pill: `HubCardBox` is shared by all sport hub cards. Needs a device look before changing the shape.
- A5 outline brand mark: the mark is a PNG asset; an outline version needs a new asset (not made here).
- B11 state list: vague; each component needs its own check. Line progress, glass toast and circle loader already match.

## Checks after batch 3

- `behaviour-check.sh`: 250 markers, 0 missing.
- `ui-check.sh`: 69 raw colours, 3 raw radii, 0 over or below baseline.
- `english-check.sh`: 37 lines, same as before (existing German keys); not verified as new-vs-old.
- `protected-check.sh HEAD`: no change in protected identifiers.

## Batch 4 (same run)

| ID | Decision | Files changed |
|---|---|---|
| C7 | Filter tile is a pill with the arrow (B-105) | `app/src/main/java/com/ipvio/stream/Dropdown.kt` |
| B9 | TLS consent dialog 22 dp like the other dialogs (B-105) | `app/src/main/java/com/ipvio/stream/TlsConsentDialog.kt` |
| B8 | Checked: the saved pick for the popup is A (Kino, 6 dp). The code matches the saved pick; the queue text was wrong | none |
| C38 | Checked: update dialog already 22 dp glass | none |

Open items in the queue (about 50) remain open. They need work on individual screens (dark overlays, multi-select, locked content, settings groups, phone pages, sport and steps layouts), and most need a build to check.

## Checks after batch 4

- `behaviour-check.sh`: 252 markers, 0 missing.
- `ui-check.sh`: 69 raw colours, 3 raw radii, 0 over or below baseline.
- `protected-check.sh HEAD`: no change in protected identifiers.
- `english-check.sh`: 37 lines, unchanged (existing German keys); not verified as new-vs-old.
- Not run: build, unit tests, device tests.

## Final status of this run (decisions "all recommended", 8 Dec 2026)

Done or decided: A1, A3, A4, A12, A13, B1, B2, B3, B4, B5, B6, B8, B9, B10, C1, C4, C5, C6, C7, C10, C14, C19, C21, C26, C31, C33, C38, D2, D3, D5, E1, E2, E3, E4, E5, E6, E7, E8, E9. (See QUEUE.md for the note on each.)

Deferred (needs plan approval or an asset): A7, B12, C2, C15, C32, C37, A5, B11, D1, D4, D6.

Still open (screen-level work, not started in this run): A6, A9/C12, A10/C20, A11/C11, B7, B13/C30, C3, C8, C9, C13, C16, C17, C18, C22, C23, C24, C25, C27, C28, C29, C34, C35, C36.

Reason: each of these needs its own component search and screen change, and the small-text sweep (B13/C30) touches about 235 places. Nothing of this was built or run on a device.

## Stop during the final pass (8 Dec 2026)

- B13 / C30 (small text 12 to 14 sp to 15 sp, about 235 places): a bulk edit across the app sources was **denied by the permission check** (destructive-action rule). Nothing was changed by that command. The sweep is not done. To continue, allow this kind of edit (or name the files so that each one can be edited on request).
- The other 26 open items were not started in this pass; they remain `open` in QUEUE.md.
- Checks after the last change (behaviour-check 254 markers, 0 missing; protected-check no change) still hold, because no further code was changed.

## Small-text sweep (B13 / C30), after your file-by-file approval

- Changed: literal 12, 13 and 14 sp (and `spx(12..14)`) to 15 sp in 42 non-player files. Per file, with Edit (replace all), after you confirmed file by file.
- Not changed: `Player*.kt` (PlayerArchive, PlayerControls, PlayerGuide, PlayerLive, PlayerPanels, PlayerScreen, PlayerTech), `DualView.kt` (live player second stream; edited by mistake, reverted to HEAD), `MultiView.kt` (live multi-view; left alone as live-core).
- Checks: behaviour-check 256 markers, 0 missing; ui-check 0 over baseline; protected-check no change.

## Still open after this pass

A6, A9/C12, A10/C20, A11/C11, B7, C3, C8, C9, C13, C16, C17, C18, C22, C23, C24, C25, C27, C28, C29, C34, C35, C36. Each needs a component search and its own change, and I did not finish them in this pass.
