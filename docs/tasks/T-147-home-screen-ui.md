# T-147 – Home screen UI pass (audit, critique, rules of DESIGN.md)

## Goal

Bring the Home screen in line with `docs/DESIGN.md` and the critique findings (F10 small text, 48 dp on tablet and phone, one main action), following `docs/UI-WORKFLOW.md`.

## Changes

- Expected files (to confirm in the analysis): `HomeScreen.kt`, `HomeParts.kt`, `HomeLayout.kt`, `Billboard.kt`: TBD after the audit.
- `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, tests: TBD.

## Audit (read only, 7 Dec 2026, step 1 and 2 of docs/UI-WORKFLOW.md)

Nothing edited. Verified by grep and reading of the code, not compiled, not on a device.

Files and size: `HomeScreen.kt` (about 90 KB, 15 raw `Color(0x…)` values), `HomeParts.kt` (about 61 KB, 0 raw colours, 16 `RoundedCornerShape`), `HomeLayout.kt` (about 12 KB, the row-order editor), `Billboard.kt` (2 `RoundedCornerShape`), plus `HomeDb.kt`, `HomeDbLogic.kt`, `HomeKeepLogic.kt`, `BillboardLogic.kt`.

Findings (file and line where read; P = priority as in the critique):

| ID | P | Where | What |
|----|---|-------|------|
| H1 | P2 | `HomeScreen.kt:558-562` | The five `QuickTile` cards use raw hex colours (e.g. `Color(0xFF6B3A0E)`), not `DS` tokens. `ui-check.sh` counts 15 in this file. |
| H2 | closed | `HomeScreen.kt:558-562`, `HomeLayout.kt:127-212` | **Closed 7 Dec 2026:** `Text` (`Lang.kt:107`) translates every call without `raw = true`. The keys "Deine Auswahl", "Meine Liste", "Immer oben", "So sieht die Reihenfolge aus" and "Versteckt" exist in the `Dict*.kt` files (checked by grep; `i18n-lookup.py` was not run). No change needed. |
| H3 | P2 | `HomeScreen.kt:1196`, `HomeLayout.kt:127-212` | Small text at 13 sp and 14 sp (Muted sub-lines, hints). DESIGN.md small text is 15 sp (F10). |
| H4 | P2 | `HomeScreen.kt` (`fontSize = 16` ×4, `fontSize = 15` ×1) | Mixed text sizes on the same screen; no use of `DS.TextHint` / `DS.TextSection`. |
| H5 | P2 | `HomeParts.kt`, 16 `RoundedCornerShape` | Radii written inline, not from `DS` (`RadiusPanel`, `RadiusButton`). Check against the radius scale (6, 8, 12, 22, pill, F3). |
| H6 | P3 | `HomeScreen.kt` `Design.k = maxWidth / 1658`, `dpx()` / `spx()` | Home uses its own scale (the second scaling system of T-140), not the size-class token. Needs a decision before tablet/phone layouts: keep, or move to `currentSizeClass()`. |
| H7 | P2 | Home layout (not checked in code yet) | Tablet and phone: Home is written for landscape TV only (T-140 facts). Touch targets 48 dp unverified. |

Not checked in this step (open for step 2 of the plan): the `audit` and `critique` commands on the screen as a whole, and the Billboard focus behaviour.

Behaviour register entries touched by Home (to be checked in any change): B-006, B-008, B-041, B-042, B-043 and the Home playlist list entry (line 130 of `docs/BEHAVIOUR-REGISTER.md`). Markers are in `HomeScreen.kt`.

## Plan (proposal, approval pending)

Scope: `HomeScreen.kt`, `HomeParts.kt`, `HomeLayout.kt`, and new named tokens in `DS` (`Ui.kt`, additions only). `Billboard.kt` only if the radii step needs it. No logic change, no storage change, no German key change.

1. **H1, quick-tile colours (`HomeScreen.kt:558-562`).** Move the five hex triples into named `DS` tokens (one per tile, KDoc line each) with **identical values**. Result: no visible change, so this step should not need a visual approval. Alternative (needs approval): map them to existing `DS` tokens, which changes the look.
2. **H2:** closed, no work.
3. **H3 and H4, small text.** Raise the small text (13 and 14 sp, `HomeScreen.kt:1196`, `HomeLayout.kt:127-212`) to 15 sp, and the mixed 16 sp / 15 sp sizes to one scale via `DS.TextHint` / `DS.TextSection`. **Visible change** (larger text): approval needed. Check overflow of the layout-editor rows at font scale 1.3 by reading the code.
4. **H5, radii (`HomeParts.kt`, 16 inline `RoundedCornerShape`).** Map each to the `DS` radius it already matches. Keep the value unless it is not on the scale; a value change is a visible change and needs approval. Also needed for the `ui-check.sh` count.
5. **Main action (one accent-filled action per screen).** Read only, 7 Dec 2026. Home has one main action in the hero: "Jetzt ansehen" (`HomeScreen.kt:1265`, `HeroButton(..., primary = true)`). "Mehr Infos" and "In Meiner Liste" are secondary (`primary = false`, lines 1266 and 1269). `HeroButton` (`HomeParts.kt:200`) does **not** fill the button with the accent at rest: with `primary = true` only the icon is accent (`Accent1`, line 217), the background stays `DS.Overlay3` with a glass line. The accent fill exists only in `ListButton` (T-145). So the rule as written in DESIGN review C2 is not met on Home today. Two options:
   - **A (recommended, no visible change):** keep `HeroButton` as it is. Home already has one primary action per screen (the accent icon). Record in DESIGN proposal that the hero uses an accent icon, not a fill. Nothing to change in code.
   - **B (visible change):** `HeroButton` with `primary = true` gets an accent fill at rest. `HeroButton` is shared: Detail (`DetailScreen.kt:558`, `567`), Search (`SearchScreen.kt` via its own private `HeroButton`, so not affected), Sport (`SportUi.kt:481`, `SportWatch.kt:152`), `Visuals.kt:176`, `203`, `DownloadUi.kt`. Decide together with open decision 1 (Detail "Play"); it is not a Home-only change.
   - **Decision (maintainer, 7 Dec 2026): option A.** Step 5 needs no code change. Option B stays open for the Detail "Play" decision.
6. **H6, scale system (`Design.k`, `dpx()` / `spx()`).** Keep unchanged in this pass. The rewrite to `currentSizeClass()` would be a separate task.
7. **H7, tablet and phone.** Read only, 7 Dec 2026 (decision rule of T-146). Results **not device tested**.
   - The whole Home layout scales with `Design.k = screen width / 1658` (`MainActivity.kt:529`, `DesignK.kt:16-23`). There is no size-class branch in the Home files, and `DS.TouchMin` / `SizeClassLogic.touchMinDp` are not used there.
   - Consequence on a phone (about 360 dp wide, `k` about 0.22): `HeroButton` at `h = 50` design px is about 11 dp high, far below 48 dp. On a tablet (about 1280 dp, `k` about 0.77) it is about 39 dp, still below 48 dp. Text floors: `typeSize` gives at least 10 to 13 sp, so small text is below the 15 sp rule on every class.
   - Conclusion: Home needs its own plan for tablet and phone (size-class scale or a separate layout), not a small fix. Not started.
   - Also found in step 3: the small text of Home is mostly `spx(...)`, not the literal `13.sp` / `14.sp` I changed. About 12 `spx` lines with 12 to 14 design px (`HomeParts.kt:390, 493-495, 583, 587, 593, 940`, `HomeScreen.kt:1141`) are still below 15 sp. Changing `typeSize` in `DesignK.kt` would affect every screen, so it needs its own decision.

Checks for every step: `ui-check.sh` (no new raw colour or radius, baseline not raised), `behaviour-check.sh` (markers of B-006, B-008, B-041, B-042, B-043 and the Home playlist entry at `docs/BEHAVIOUR-REGISTER.md` line 130). A JVM test is only needed if logic changes; steps 1 and 4 are value moves, so the report says "no test, no logic change".

Test steps for the maintainer (TV, Fire TV first): D-pad order over tiles, Billboard and rows unchanged; focus white with dark ink; Back behaviour; a long title and a large font (1.3) without clipped text; the Home row editor (`HomeLayout.kt`) still shows the German-to-English labels in English.

Approval needed before steps 3, 4 and 5 (visible change). Step 1 can start after approval of this plan. Nothing has been implemented.

## Step 3 extension (done 7 Dec 2026, not compiled, not device tested)

Nine `spx(12|13|14)` text lines of the Home files now use `DS.TextHint` (15 sp): `HomeScreen.kt:1141`, `HomeParts.kt:390, 493, 494, 495, 583, 587, 593, 940`. Left on purpose: the `LIVE` badge (`spx(10)`, `HomeParts.kt:482`) and the `JETZT` badge (`spx(11)`, `HomeParts.kt:933`); badges are not small text in DESIGN.md, the maintainer decides. Card titles at `spx(15)` (`HomeParts.kt:491, 932`) stay: they are titles, not hints.

## Plan tablet and phone (proposal, approval pending)

Problem (read only, step 7 above): every Home size is `dpx(x) = x · Width / 1658`. On a phone the cards and buttons become too small to touch (`HeroButton` about 11 dp high), and on a tablet they stay below 48 dp.

1. **Touch minimum (smallest step, visible on phone and tablet only).** In `HeroButton` and the Home buttons: `heightIn(min = DS.TouchMin)` when the size class is not TV. No change on TV, where the focus ring marks the target. Uses the existing `SizeClassLogic.touchMinDp`.
2. **Phone layout of Home (larger, needs its own plan).** Options:
   - **A:** a separate scale for the phone size class (for example `Design.k` from the card width instead of the screen width, so cards keep a usable size); one card column or a shorter row.
   - **B:** a separate phone Home composition (vertical list of rows with a fixed card size).
   - Recommendation: A first, because it reuses every row and only changes the size input. B only if A does not fit.
3. **Tablet.** Same scale question as phone, with the tablet size class. Decide after step 2.
4. **Test steps:** tablet and phone results are **not device tested**; the maintainer does not test them (decision of 7 Dec 2026), so the report says so.

Approval needed for step 1 (visible on tablet and phone) and for the choice A or B in step 2. Nothing implemented.

## Not changed

Player, playlist sources, EPG, stored names, German UI keys.

## Acceptance criteria

1. TBD after the audit and the approved plan.

## Risks

- Visible change: plan approval needed.
- Depends on T-145 (button look) and T-146 (size classes on phone).

## Documentation

`docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`.

## Test results

- Everything: not run (plan only, no code written for this task yet unless stated in Goal).

## Status

Tablet and phone step 1 done (7 Dec 2026): `HeroButton` (`HomeParts.kt:200`) is at least 48 dp high when `currentSizeClass()` is not TV. `HeroButton` is shared, so Detail, Sport and Visuals also get the 48 dp minimum on tablet and phone; their TV behaviour is unchanged. Not compiled, not device tested. Other buttons on Home (`DetailPill`, `PillButton`) are not changed. Step 2 (phone scale, option A) still waits for approval.

Approved by the maintainer (7 Dec 2026, "ja") for steps 1 and 3. Step 4 dropped: H5 was wrong, `HomeParts.kt` already uses `DS` radius names everywhere. Step 5 (accent main action) waits for open decision 1 and T-145. Done, not compiled, not device tested: step 1 (quick-tile colours as `DS.TileLive` … `DS.TileMyList` in `Ui.kt`, same values), step 3 (13 and 14 sp to `DS.TextHint` in `HomeScreen.kt:1196` and `HomeLayout.kt`). `ui-check.sh`: 69 raw colours, one entry below baseline (the maintainer decides on `--update`). `behaviour-check.sh` run with an equivalent grep, 239 markers, 0 missing (the script's own regex finds nothing in this Git Bash, not investigated). No new register entry: no behaviour changed. Test steps for the maintainer: see the plan above, plus the tile subtitles and the row editor at font scale 1.3.
