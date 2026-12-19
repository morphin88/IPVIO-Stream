# T-224l – The rest on phone and tablet (audit M22, B2 to B4, P9 to P11, P14, P15, wording) and the open list of T-224

Part of T-224 (`docs/tasks/T-224-phone-usability-audit.md`, audit `docs/quality/mobile-audit-2026-12.md` sections 8, 6, 9, 11 to 13).
Last subtask of T-224. Branch `claude/t-224l-rest` is based on `claude/t-224k-sports` (PR #328): **merge only after #328**, and with it everything before it (see the merge order below). PR: #330.

## Goal

The remaining majors and the cheap minors of the audit that belong to no earlier subtask work by touch in landscape. Every change is guarded by `isTouch()` (or `MobilePrefs.isMobile`, where the existing "Up" / "Down" pills already depend on it); TV and Fire TV keep their code path. Decisions are in `RestTouchLogic.kt` (pure, JVM test).

## Changes

| Finding | Change | File |
|---|---|---|
| M22 | Archive page: a tap on a channel selects it (`selId`, memory updated) instead of moving to the shows of the old channel; a long press on a show fills the description (`tapOrHold`), a tap plays; rows `touchHeight` | `ArchivePage.kt` |
| B2 | Simple mode PIN overlay takes taps (`pointerInput` + `detectTapGestures`, touch only, no focus) | `Boomer.kt` |
| B3 | Simple mode appearance: preview hidden on touch (label rows already scroll or wrap) | `Boomer.kt` |
| B4 | Downloads: `BackHandler` closes an opened series first, touch only (TV keeps today's Back) | `DownloadUi.kt` |
| P9 | Update dialog: release notes scroll in a box of at most 160 dp on touch | `UpdatePrompt.kt` |
| P10 | What's new: key hint "Up / Down scrolls" hidden on touch | `WhatsNew.kt` |
| P11 (D8) | Donate: a tap on the PayPal / Ko-fi line opens the existing link in the browser (touch only, https only, the two fixed links of `Donate`); QR text without "scan with the phone camera" on touch; toast when no app opens it | `Donate.kt`, `DictT224l.kt`, `Lang.kt` |
| P14 | Menu editor and Home layout editor: touch hint ("Tap: pick up or drop ..."), no miniature (condition `MobilePrefs.isMobile`, the same as the "Up" / "Down" pills) | `MenuEditor.kt`, `HomeLayout.kt`, `DictT224l.kt` |
| P15 | Diagnostics report box 300 dp on touch (380 on TV unchanged) | `SettingsHub.kt` |
| M4 | already done by T-224a (`touchHeight` in `Dropdown.kt`), audit marked | - |

Not changed: preference names and keys, stored files, backup keys, manifest, routes, German source texts, player, playlist sources. No new dependency, no Gradle change.

## Open after T-224a to T-224l (overview)

Nothing below is a blocker. Findings of earlier subtasks were **not** touched here.

### Still open, belongs to T-224a to T-224k (not touched by T-224l)

| Finding | Severity | Subtask | Why open |
|---|---|---|---|
| V8 long press in the player channel list (favourite category, channel menu, recent chip) | major | T-224h | **done in T-224m** (B-239), not device tested |
| V11 guide header (picture and details take 238 dp) | major | T-224h | **done in T-224m** (B-239): no picture and a lower header on touch, not device tested |
| V12 tiny show blocks in the guide, two-step tap | minor | T-224h | not in the approved scope |
| V14 channel numbers | minor | T-224h | accepted (the list replaces it) |
| V16 time bubble while dragging the seek bar | minor | T-224h | not in the approved scope |
| V18 error box and trailer dialog without "Close" | minor | T-224h | not in the approved scope (Back works) |
| V19 first button looks selected on touch | minor | T-224h | not in the approved scope |
| V20 key hints in the player ("Left: channel list ...") | minor | T-224h | needs new texts and the player is protected |
| V21 multi view header pills | minor | T-224h | not in the approved scope |
| L3 Live TV panel follows the focused channel | major | T-224e | decision D7: one tap starts the channel, no change |
| L5 right panel of Live TV has no scroll | minor | T-224e | information only |
| L10 playlist switch popup height | minor | T-224e | minor |
| P4 update card row (`UpdateCard.kt`) | minor | T-224j | its first element is a weighted toggle that does not fit a `FlowRow` |
| H2 sidebar entry of the phone search | minor | T-224j / T-224d | opens a card that asks to scan with the same phone; the card scrolls since T-224j; T-224d removes the entry on touch (PR #321) |
| P5 previews on focus in settings | minor | - | accepted in the audit |
| P12 pages that are a target for "send from your phone" | minor | - | still useful as a target, no change |
| T6 match header scrolls away | minor | T-224k | minor |
| T7 player page left column | minor | T-224k | fits (about 250 dp) |
| T8 info rows that look tappable | minor | T-224k | also on TV, no change |
| T9 Back on the sports hub | minor | T-224k | follows G5 of T-224d (PR #321) |
| S5 help text of the content choice still names OK | minor | T-224c | needs a new text (PR #320) |
| G2 dialogs (own window) may show the bars | minor | T-224b | **unverified**, device check (PR #318) |
| A4 no phone card on compact screens | minor | - | right on a phone, no change |
| H8 big picture height on a phone | minor | - | usable, the list scrolls |

### Open, no subtask, needs the device first

| Finding | Why open |
|---|---|
| G7, P8 text fields low on a page may be covered by the keyboard | **unverified**; fix `imePadding()` only if the device check shows it (task 15, step 8) |
| G6 portrait | out of scope (D1) |
| M12, M15, M17, M7, G4 | accepted or Back works (audit marked) |

### Open from this task

| Item | Why open |
|---|---|
| B3 label rows | the label rows of simple mode settings already scroll or wrap; not changed |
| P16 dialogs 720 to 760 dp wide | fit in landscape (about 1110 app dp); no change |
| Long press on an archive show | no visible hint (a new text would be needed); **unverified** if users find it; a tap still plays |
| Native review | `DictT224l.kt` was written by the assistant, not checked by native speakers |

## Merge order (all T-224 PRs into `dev`)

1. #319 T-224a touch foundation (everything depends on it)
2. #318 T-224b system bars (independent, based on `dev`)
3. #320 T-224c first start (after #319)
4. #321 T-224d Home shell (after #319)
5. #322 T-224e Live TV (after #319)
6. #323 T-224f lists (after #322)
7. #324 T-224g detail (after #323)
8. #325 T-224h player (after #324)
9. #326 T-224i search (after #325)
10. #327 T-224j settings (after #326)
11. #328 T-224k sports (after #327)
12. #330 T-224l this task (after #328)

#318, #320 and #321 are not in the chain of #322 to #330 (they are separate branches from `dev` / #319). Trivial conflicts are expected in `CHANGELOG.md`, `docs/BEHAVIOUR-REGISTER.md`, `docs/TESTING.md`, `docs/tasks/WORK_STATE.md`, `docs/quality/mobile-audit-2026-12.md` and `Lang.kt` (register lines: #318 B-228 / T52, #320 B-229 / T53, #321 B-230 / T54, #322 B-231, #323 B-232, #324 B-233, #325 B-234, #326 B-235, #327 B-236, #328 B-237, this task B-238 / T62).

## Checks

- Ran: `RestTouchLogicTest` (7) + `DictT224lTest` (4), 11/11 (kotlinc 2.0.21, JUnit from the Gradle lib folder); syntax read of the ten changed Kotlin files with kotlinc (no syntax error; the unresolved Android symbols are expected); `behaviour-check.sh` 603 markers, 0 missing; `ui-check.sh` 0 entries over baseline.
- Not run: Gradle build, device, `protected-check.sh` and `english-check.sh` (both need `origin/main`, not present in this checkout).
- Test steps: `docs/BEHAVIOUR-REGISTER.md` B-238. Status: done, **not device tested**. The device check of the whole main flow (audit section 15, D3) is due now.
