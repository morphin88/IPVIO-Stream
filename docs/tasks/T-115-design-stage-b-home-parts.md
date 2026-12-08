# T-115 Design stage B, package 2: Home parts

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-b-2-home-parts` (from `ui/redesign`). Depends on T-112, T-113, T-114. Approved by the maintainer ("stage B approved as a whole"; plan confirmed, billboard strictly as in DESIGN.md 4.6: "we stick to the design and look at it while testing").

## Goal
Move the home building blocks to the design tokens (DESIGN.md 2 to 4). Look only: no text, logic, focus order, focus requester or key handling changed.

## Affected files
| File | Change |
|---|---|
| `HomeParts.kt` | Cards (poster/title, landscape, preview, channel now, channel detail, quick tile): `RadiusCard`, 4 dp white focus frame (`drawnBorder`, animated with `focusTween()`), rest line `DS.Line`, no focus surface change; scale animations use `focusTween()`; progress as 3 dp line without track; LIVE on channel stills and "JETZT" as outline badges; hero and detail buttons glass with `DS.Line`/`DS.GlassLine`, pill radius token; score row marks use `DS.ImdbYellow`/`DS.TomatoRed`; grey texts `Tok.TextMid`/`Tok.TextLow`; picture scrims as black alpha |
| `HomeLayout.kt` | Edit bar and overview panel `RadiusField`, overlay tokens; "hidden" row in `DS.Gold`/`DS.GoldSoft` |
| `Billboard.kt` | Gradients from the left and the top removed: one fade from the bottom only (normal and cinema view); progress line 3 dp without track; `Kicker` bar without glow (shadow removed) |
| `Ui.kt` | Only added tokens `DS.ImdbYellow`, `DS.TomatoRed`, `DS.GoldSoft` (KDoc), no existing token changed |
| `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`, `docs/DESIGN.md`, `docs/tasks/WORK_STATE.md`, `.claude/scripts/ui-check-baseline.txt` | B-072, user line, status, handoff, lower baseline (Billboard, HomeLayout, HomeParts no longer listed) |

None of the three screen files is changed by the playlist branches (checked with `git diff --name-only origin/dev...origin/<branch>`).

## Interpretations (tell the maintainer)
- The dimming of the neighbour cards (`dimA`) and the dark scrims inside cards stay (readability, not a focus or token rule). Their colours are black with alpha instead of near-black hex values.
- Brand colours of IMDb and Rotten Tomatoes stay as colours, now named tokens.
- Billboard: the title, buttons and info stand on the picture without a left or top gradient (DESIGN.md 4.6). On bright pictures the text can be hard to read: look at this while testing; the old left gradient is in git history (`Billboard.kt`, before T-115).

## Risks
- Visible change on the home screen (approved). Billboard readability on bright pictures.
- Without a type check here, a compile error is possible; CI and Android Studio will show it.

## Device test steps
1. Home: move through a poster row. The focused card has a 4 dp white frame and small corners, grows a little, no shadow; the other cards stay dimmed as before.
2. Home, "Live TV" row: the focused card has the white frame; the still picture shows a red outline "LIVE"; progress is a thin line at the bottom without a bar behind it.
3. Favorites page with channel detail cards: white frame on focus, "JETZT" is an outline, thin progress line.
4. Home quick tiles (if shown): white frame on focus, small corners.
5. Big preview (focus a card in a lower row): the picture on top is free, only the bottom fades into the background. Check that title and buttons are still readable on a bright picture.
6. Calm trailer (T-107): after 3 s the fade-out still works; the bottom gradient disappears too.
7. Detail page buttons and hero buttons ("Watch now", "More info"): glass with thin line, white when focused.
8. Home edit mode (Settings > View > Start page layout): bars have 12 dp corners; a hidden block shows "Hidden" in gold on a faint gold surface.
9. Score row (IMDb, Tomatoes) still shows in its colours.

## Test results
- Syntax check of `HomeParts.kt`, `HomeLayout.kt`, `Billboard.kt`, `Ui.kt` with kotlinc 2.0.21 (no Android classes): 59 errors before and 59 after, the same list, no new error.
- `.claude/scripts/ui-check.sh`: exit 0; raw colours 306 → 286, raw radii 74 → 72 (baseline lowered).
- `.claude/scripts/behaviour-check.sh`: 96 markers, 0 missing.
- `protected-check.sh`: no change in protected identifiers. `english-check.sh`: no German word in added lines.
- Not built, not device tested. No JVM test (look only).
