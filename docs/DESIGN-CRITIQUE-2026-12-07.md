---
target: saved UI selection vs docs/DESIGN.md
p3_count: 3
url: 
pr: 
title: "UI selection critique"
total_score: 27
max_score: 40
na_heuristics: 
p0_count: 0
p1_count: 1
p2_count: 9
heuristics: [{"n":1,"score":3},{"n":2,"score":3},{"n":3,"score":3},{"n":4,"score":2},{"n":5,"score":3},{"n":6,"score":3},{"n":7,"score":3},{"n":8,"score":3},{"n":9,"score":2},{"n":10,"score":2}]
target_identity: "file:/home/user/ipvio-stream/docs/DESIGN.md"
target_fingerprint: "sha256:eddeda3964b91666b14c17334951115029f887bcdf7eb6d486b7a32e43a81799"
target_path: /home/user/ipvio-stream/docs/DESIGN.md
timestamp: 2026-12-07T04-01-00Z
slug: docs-design-md
---
Method: design review only (detector not applicable, native Android platform). Target: the saved UI selection of the maintainer (rounds 1 to 8, logo ignored) compared with `docs/DESIGN.md`, the T-140 `ListButton` and the code. Nothing in the app code was changed.

# Critique: saved UI selection (rounds 1 to 8) against DESIGN.md and T-140

> **Superseded (December 2026):** the look described here is not current. [DESIGN.md](DESIGN.md) is the binding design system.

## Sources read

Picks read from the artifact databases (data, not text): round 1 `picks/current` (10), round 2 `picks/round2` (12), round 3 `picks/round3` (12), rounds 4 to 6 `picks/rounds4to6` (37), round 8 `picks/logoAndBase` (5, logo favourites ignored). 76 picks in total. Variant names were decoded from the page sources. Code facts checked: `Ui.kt` (`DS`, `ListButton`), `General.kt` (fonts), `res/font`, `PlayerLive.kt` (channel info gradient), `Look.kt` (`onAccent`).

## Design Health Score (whole selection as a system)

| # | Heuristic | Score | Key issue |
|---|-----------|-------|-----------|
| 1 | Visibility of System Status | 3 | Counts on the loading screen, progress hairline, now-playing dot are good. Next point: F10 |
| 2 | Match System / Real World | 3 | TV reading distance is the stated driver, but small text is still 12 to 14 sp in code (F10) |
| 3 | User Control and Freedom | 3 | Hard cut and one focus language keep the remote predictable |
| 4 | Consistency and Standards | 2 | Primary button has its own focus language (F1), four radii for pressable rows (F3), DESIGN.md stale (F4). F1, F3, F4 -> 3 |
| 5 | Error Prevention | 3 | Danger style is clear, but a confirm step is not part of any pick (F9) |
| 6 | Recognition Rather Than Recall | 3 | Titles under posters must stay (F6) |
| 7 | Flexibility and Efficiency | 3 | Seek preview picture may have no data source (F8) |
| 8 | Aesthetic and Minimalist Design | 3 | Calm cinema look is coherent. Accent fill on the main button stretches the "accent = small signals" rule (F5) |
| 9 | Error Recovery | 2 | Error state "large text left, grey code" is picked, but no screen has the code yet (DESIGN.md section 8) |
| 10 | Help and Documentation | 2 | Key hints as grey text at the bottom is quiet; no first-use hint on the new Add playlist screen |
| **Total** | | **27/40** | **Acceptable** |

## Design Specificity Verdict

The selection is authored for this product: white focus, 6 dp pictures, glass pills, hairline progress, vignette, no glow. It would not fit a phone app. The split "pictures are small rectangles, things you press are pills" is a real idea. It is broken by the rows: toggle row 22 dp, select row 6 dp, sidebar and field 12 dp, `ListButton` 8 dp.

Deterministic scan: not applicable (native platform).

## What works

- One focus language for everything (white fill, dark ink, 1.04, 160 ms, no shadow). It reads from 3 m and is cheap on weak devices.
- Content first: posters carry the colour, chrome stays dark; vignette instead of gradients.
- The picks that follow device facts: hairline progress, keep the dark gradient for the channel info, striped sport table, compact density.

## Findings

| ID | P | H | Where | What | Fix |
|----|---|---|-------|------|-----|
| F1 | P1 | 4 | `ListButton` (`Ui.kt:266`), primary | Primary keeps the accent fill when focused and only gets a ring. Every other button turns white. Two focus languages; a ring on a green fill is weak | Focused primary: white fill, dark ink, like every other button. At rest it stays accent |
| F2 | P2 | 4 | `ListButton` ink | Primary text uses `DS.FocusInk` on `Accent1`. On dark accents (Eisblau `#0E7490`) contrast is about 3.6:1. `OnAccent` already exists in `Look.kt` | Use `OnAccent` for the primary text |
| F3 | P2 | 4 | `DS.RadiusButton` 8 dp | A new radius outside the scale (6, 12, 22, pill). Pressable rows now use 6, 8, 12 and 22 | Remove `RadiusButton`; use `RadiusPanel` 22 dp for full-width row buttons (same as toggle rows) |
| F4 | P2 | 4 | `docs/DESIGN.md` | Stale: Manrope, "loading: spinner only", "Today in code" columns, open list, dead path `ic_brand_mark.png`, no list button | Apply the proposal in `DESIGN-proposal-2026-12-07.md` (maintainer edits the file) |
| F5 | P2 | 8 | Primary accent fill | DESIGN.md: accent is for brand and small signals. A full-width accent button is the largest accent area on a screen | Allow it for exactly one main action per screen and write the rule down |
| F6 | P2 | 6 | Round 8 `cardTitle` = no text | Overridden by the maintainer (titles stay). Right call: IPTV posters are often missing or generic | Keep titles; remove "no title" from DESIGN.md 4.2 |
| F7 | P2 | 4 | Body text "Inter 18 light" | `res/font` has no Inter Light (regular, medium, semibold, bold, extrabold only) | Use Regular, or add `inter_light` (OFL asset, needs approval) |
| F8 | P2 | 7 | Seek bar with preview picture | Needs a thumbnail source. Live and most Xtream/M3U VOD have none (unverified) | Time bubble by default; picture only where a source exists. Player is protected: own plan |
| F9 | P2 | 5 | Danger action = red outline | The pick has no confirm step. Delete playlist or reset removes user data | Verify existing dialogs; require a confirm dialog for data-removing actions |
| F10 | P2 | 2 | Small text | Pick: 15 sp semibold. T-140 facts list 12, 14, 16, 17 sp still in use | Sweep with `DS.TextHint`; one task per screen |
| F11 | P3 | 4 | `DS` tokens | Three reds (`Danger`, `Error`, `LiveRed`), two ambers (`Gold`, `Warning`). `DS.Danger` has no user left (grep) | Remove `Danger`; decide `LiveRed` vs `Error` (the player already uses `Error` for live) |
| F12 | P3 | 4 | Tabs "dot before active tab" | No active tab exists in the app (WORK_STATE) | Drop from the list until a tab bar exists |
| F13 | P3 | 4 | Font pair | Round 8 stored Manrope + Inter, later "no new font". Code has Outfit + Inter, and a 7-way font setting | Outfit + Inter is the default pair; document it |

P0 0, P1 1, P2 9, P3 3.

## Open questions resolved

1. **Page title.** Take only the font of facet D: Outfit 44 bold. The meta line is "text with dividers, year in accent" (round 2). The Manrope entry in DESIGN.md is replaced.
2. **Channel info when zapping.** Dark gradient as today. The stored "glass card at the bottom" was overruled by the maintainer in the round 4 to 7 text and its decided list. Code: `PlayerLive.kt:104` (vertical gradient to `#E6000000`). DESIGN.md 4.7 already says so. No code change.
3. **Font.** Outfit + Inter, no Manrope (decision 5 and 6 Dec). Stored round 8 pick is superseded.

## Keep / change / drop

See `DESIGN-proposal-2026-12-07.md` for the list and the DESIGN.md text.

## Persona red flags

- **Sam (accessibility / low vision, on a TV couch):** 12 to 14 sp texts, 3.6:1 text on accent buttons (F2, F10).
- **Jordan (first timer, Add playlist):** the primary is the only button that does not turn white when focused, so the focus is hard to find (F1).
- **Elderly family member (Simple mode):** big channel numbers are picked and done; no further red flag.

## Questions to consider

- Does one accent-filled button per screen earn its place, or should the main action be the first white-focused pill?
- Should the whole row-button family (list button, toggle row, select row) share one radius and one height?
