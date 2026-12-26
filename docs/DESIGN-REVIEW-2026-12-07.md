# Second opinion on the UI selection critique (2026-12-07)

> **Superseded (December 2026):** the look described here is not current. [DESIGN.md](DESIGN.md) is the binding design system.

Status: **review only.** No app code and no `docs/DESIGN.md` change. Everything below is a proposal for the maintainer. Nothing was compiled or run on a device (no Gradle, no Android SDK, no device here).

Inputs: `PRODUCT.md`, `docs/DESIGN.md`, `docs/DESIGN-CRITIQUE-2026-12-07.md`, `docs/DESIGN-PROPOSAL-2026-12-07.md`, the picks read again from the databases of the five selection artifacts (data only, logo ignored), and the code (`Ui.kt`, `AddPlaylistScreen.kt`, `res/font`).

Method: independent read of the picks and the variant definitions in the artifact pages, then a comparison with DESIGN.md, the code and the critique. This is a manual second opinion. The Impeccable detector cannot judge Kotlin (see section 1, point 5).

## 1. Impeccable setup (`/impeccable doctor` and related checks)

Nothing was repaired. Each point waits for the maintainer.

| # | Finding | Fact checked here | Proposed action (needs your OK) |
|---|---|---|---|
| 1 | **Impeccable does not see `docs/DESIGN.md`.** `impeccable context` and `doctor --json` both report `designPath: null`, also with `--target docs/DESIGN.md`. It looks for `DESIGN.md` in the repository root. So none of its commands read the design rules today; only `PRODUCT.md` is loaded. | Verified by running both commands. This is the most important finding and it was not on the known list. | Option A: a root `DESIGN.md` that is a symlink to `docs/DESIGN.md` (no copy, no drift; symlinks need care on Windows checkouts). Option B: a short root `DESIGN.md` stub with the token summary and a link to the full file (can drift). Option C: change nothing and let every workflow step name `docs/DESIGN.md` explicitly (this is what `docs/UI-WORKFLOW.md` does now). Recommendation: C now, A later if the maintainer works on Linux or Mac only. |
| 2 | Known item (a), "dead path `res/drawable/ic_brand_mark.png`": **not dead.** The file exists at `app/src/main/res/drawable/ic_brand_mark.png`. DESIGN.md writes the path in short form. | `find app/src/main/res -name 'ic_brand_mark*'`. The doctor could not report it because it never read the file (point 1). | Optional: write the full path in DESIGN.md section 5. The proposal line "remove the dead path" (DESIGN-PROPOSAL section B, last line) should be dropped. |
| 3 | Known item (b), no design hook: confirmed. `hooks status`: enabled in config, **not wired** in any harness. | Verified. In addition, `hooks.md` lists the file types the hook scans (`.tsx`, `.html`, `.css`, ...). `.kt` is not on the list, so a wired hook would stay silent on this project (read from the reference, not tested). | Do **not** install it. Keep `.claude/scripts/ui-check.sh` and `behaviour-check.sh` as the mechanical gate. Optional later: a Claude Code hook that runs `ui-check.sh` after a `.kt` edit (separate decision, uses the `update-config` skill). Consider `hook.enabled: false` in `.impeccable/config.json` so `hooks status` stops reporting a pending repair (done only through `impeccable hooks off`). |
| 4 | Known item (c), `"telemetry": false` and critique snapshots. | The config key is `false`. `.impeccable/critique/` **does not exist** and is **not** in `.gitignore` (the ignore list covers config.local, hook cache, images, live files). The T-140 task file mentions an archive path there; the files are not in the repository. The snapshots of 7 Dec live in `docs/` as the critique file. | Decide: keep `telemetry: false` (matches "no service of ours", PRIVACY.md; my recommendation). Decide where snapshots go: commit them under `.impeccable/critique/`, or add that folder to `.gitignore`. Until then keep the critique files in `docs/`. |
| 5 | `impeccable detect` on a Kotlin file runs regex matching only and says so: element rules (tiny text, low contrast) do not run; "findings are an undercount, not a clean bill of health". | Ran it on `Ui.kt`: 0 findings, with that warning. | Never report "detector clean" as a quality statement for this app. |
| 6 | `behaviour-check.sh`: 236 markers, 0 missing. `ui-check.sh`: 84 raw colours, 3 raw radii, 0 over baseline. | Run today, both exit clean. They do not depend on Impeccable and do not conflict with it. | Keep both as the gate. They are not a device test. |

## 2. Which Impeccable Android rules apply

`reference/android.md` is written for Material 3 phones. This project is TV-first, uses no material3, and `PRODUCT.md` makes `docs/DESIGN.md` the visual authority. Proposed rule (to be written into `PRODUCT.md` "Capabilities and Constraints" or `docs/UI-WORKFLOW.md`, maintainer decides where):

| Impeccable Android rule | Decision | Reason |
|---|---|---|
| 48 x 48 dp touch targets, 8 dp apart | **Adopt** on tablet and phone | Already in PRODUCT.md and `SizeClassLogic.kt`. On TV the focus target is what counts. |
| sp units, never fixed px | **Adopt** | PRODUCT.md: 15 sp minimum for small text. Note: the code scales with `dpx()`/`spx()` (design units); that is the project way and stays. |
| System Back always works | **Adopt** | PRODUCT.md. Open check: Back twice during a load (T-140, not device tested). |
| Edge-to-edge and window insets | **Adopt for phone and tablet**; TV keeps the TV-safe margins `DS.PageX/PageY` | TV overscan margins are in DESIGN.md. Unverified for the phone layouts; part of the Add playlist step. |
| Dark theme as first-class | **Adopt** | The app is dark; other themes are user choices. |
| Material 3 components, colour roles, tonal elevation | **Do not adopt** | Project decision: no material3. DESIGN.md tokens replace colour roles; no elevation shadows (focus is white, no shadow). |
| Roboto as system face | **Do not adopt** | Outfit (headings) and Inter (text), DESIGN.md 2.2. |
| Navigation bar (phone) / rail (tablet) | **Not applicable now**; open question for the phone layouts | The app uses a sidebar and a header, TV-first. A phone navigation pattern is a separate decision when the phone layouts of Home come up. |
| Dynamic Color (Material You) | **Do not adopt** | Users pick colour themes in the app. |
| Snackbar for transient feedback | **Adopt in spirit**: the glass pill toast (`AppToast.kt`) | DESIGN.md 4.4. |
| One FAB, one primary action | **Adopt as "one main action per screen"** | Matches the maintainer answer for F5. |
| Material motion, Remove-animations setting | **Adopt the setting only** (Motion off); keep the hard cut and 160 ms focus | DESIGN.md 3. |
| Screenshots from emulator or device only | **Adopt**; the maintainer provides them | Claude has neither. |

Rule for conflicts: DESIGN.md and PRODUCT.md win over `android.md`. Where `android.md` asks for something DESIGN.md does not cover, Claude asks before writing code.

## 3. Second opinion on the 76 picks

### 3.1 What I confirm

Decoded from the variant definitions in the artifact pages and compared with DESIGN.md, these match: badge = outline 6 dp; section header = Outfit 26 bold, no mark, count on the right; page title = Outfit 44 bold; input = ring with gap, 12 dp; poster = 6 dp with a 4 dp white frame; motion = 1.04, 160 ms; toggle row = 22 dp; tabs = dot before the active tab; select row = 6 dp plain row; settings hub = tile grid; colour choice = mini preview; PIN = dots plus number pad; steps = numbers joined by a line; notice = stripe on the left; key hints = grey text with dividers; settings group = heading plus one line; multiple choice = eye; QR left, steps right; search = own keyboard left; filter = "Genre: Thriller" pills with a dropdown arrow; category list = plain list with counts; cast = round photos; rating = in the meta text; profiles = big circles; poster marks = icons in a dark circle; locked = blurred with lock; new episodes = outline badge. Round 8 was read as data (5 picks; the 3 logo favourites ignored).

### 3.2 Where the first critique must be corrected

| # | Item in the first critique or proposal | Correction | Effect |
|---|---|---|---|
| C1 | "76 picks" (37 in rounds 4 to 7) | The database holds **38** keys in `rounds4to6`, so the total is 10 + 12 + 12 + 38 + 5 = **77** (logo favourites not counted). | Count only. |
| C2 | F5 and F1 treat the accent-filled main button as coming from the picks. | The pick `btnPrimary = b` (pill variant) is **glass with a 1 dp line at rest**, accent only on focus (a spring focus that round 2 `focusColor = c` "white everywhere" overruled). The accent fill at rest is the T-140 list row, **not a pick**. The old "today" card (`h`) was an accent tint at 32 %. | The accent-filled main action is a **new rule decided on 7 Dec**, not a stored pick. It must be written as a change of DESIGN.md 4.1, not as "keep". |
| C3 | Proposal section B adds a "row button" row to 4.1 and one bullet to section 1. | DESIGN.md 4.1 still says the primary button (for example "Play") has a **glass** fill at rest. That row now contradicts the new rule. | The proposal must also say whether the Detail "Play" pill stays glass (only row buttons are accent) or becomes accent. Open question 1 below. |
| C4 | Proposal section B last line and F4: remove "the dead path `ic_brand_mark.png`". | The file exists (section 1, point 2). | Drop that line from the proposal. |
| C5 | F1 to F3 are called "three lines of code". | `DS.RadiusButton` has **four** uses in **two files**: `Ui.kt:136` (definition), `Ui.kt:272` and `Ui.kt:277` (`ListButton`), `AddPlaylistScreen.kt:594`. The focus ring on `ListButton` (`Ui.kt:277`) also goes away with a white focus. | The fix is still small, but the plan must list both files and look at `AddPlaylistScreen.kt:594` first. |
| C6 | Critique "What works" and heuristic 8 accept the accent fill. | A full-width accent button is the largest accent area on a screen, and the white focus on an accent fill needs a visible rest state. With `OnAccent` text the rest state is fine; on the dark accents (Ice blue `#0E7490`) check contrast of the **white focus fill against the accent neighbours**, not only the text. | Add to the F1 to F3 test steps: check all four themes (IPVIO Navy, Vampire, Sunburn, Ice blue), focused and at rest. Contrast numbers can only be calculated here. |
| C7 | F9 "Danger action has no confirm step". | The pick is a **style** (red outline). Whether a confirm dialog exists is a code fact I did not verify. | Keep F9 as "verify existing dialogs" (as written), not as a defect. |
| C8 | Heuristic table row 4 shows a score of 2 with "F1, F3, F4 -> 3". | The table scores the selection as it stands, then a fixed value in the same cell. Total 27 is the sum of the first values. | Cosmetic. Read the cell as "2 now, 3 after F1, F3, F4". |
| C9 | The critique says the snapshot goes to `.impeccable/critique/`. | The folder does not exist and is not git-ignored (section 1, point 4). | Decide the place (open question 5). |

### 3.3 Additional observations (not in the first critique)

- `nowPlaying = b` shows a pulsing dot with a text label ("playing" in the page). DESIGN.md 4.2 says "plus Live". On a live list "Live" repeats the section; the English label should be taken from the dictionary when it is built. Low priority.
- "Remote first" (PRODUCT.md principle 1) also applies to the phone pairing page: the new row buttons must be reachable with D-pad order top to bottom; this is only checkable on a device.
- F10 (small text sweep) and the 48 dp work overlap on tablet and phone. Do them in the same screen task, not in two passes.

### 3.4 What I could not check here

Contrast was only calculated, nothing was rendered. Nothing was compiled, no test was run, nothing was seen on a device. The detector does not evaluate Kotlin. Statements about how a screen "looks" are therefore reading of code and picks, not observation.

## 4. Open decisions for the maintainer

1. Accent main action: only row buttons (`ListButton`), or also the Detail "Play" pill?
2. Impeccable and DESIGN.md: option A (symlink), B (stub) or C (name `docs/DESIGN.md` in every step)?
3. Design hook: leave it unwired (recommended) and set it off in the config?
4. `telemetry: false`: keep?
5. Snapshots: commit under `.impeccable/critique/` or git-ignore?
6. Android rules table in section 2: accept, and where does it live (`PRODUCT.md` or `docs/UI-WORKFLOW.md`)?
7. Release of the evaluation, so that F1 to F3 can start with its own plan (C5, C6 included).
