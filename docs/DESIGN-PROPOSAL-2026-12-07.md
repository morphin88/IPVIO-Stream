# Proposal for docs/DESIGN.md (2026-12-07)

> **Superseded (December 2026):** the look described here is not current. [DESIGN.md](DESIGN.md) is the binding design system.

Status: **proposal only.** Maintainer answers (7 Dec 2026): one accent-filled main action per screen becomes a rule (F5); F1 to F3 on `ListButton` are to be implemented as a small T-140 fix after the maintainer releases this evaluation. Only the maintainer edits `docs/DESIGN.md`. Source: critique `docs/DESIGN-CRITIQUE-2026-12-07.md`. No app code is changed by this file.

## A. Keep / change / drop list

### Keep (picked, matches the code or the rules)

Focus motion (1.04, 160 ms, no shadow); white focus everywhere; glass pill buttons; section header Outfit 26 with count on the right; input field with ring; poster 6 dp with 4 dp white frame; outline badges; popup 6 dp; dialog glass 22 dp centred; toast glass pill at the bottom; empty state with ghost posters; loading as ring (small areas); loading screen with counters; compact density; progress hairline; live tile with progress; background vignette; billboard fade from the bottom only; episode row with picture; seasons as round numbers; guide as lines; icons only in round header buttons; line icons 2 dp; hard cut between screens; sidebar as today; settings hub as tile grid; settings group heading with one line of explanation; select row 6 dp; steps joined by a line; notice with accent stripe; key hints as grey text with dividers; PIN as dots and number pad; colour swatches with mini preview; QR left, steps right; profiles as big circles; round cast photos; rating in the meta text; posters marks as icons in a dark circle; locked content blurred with lock; NEW outline badge; ARCHIVE outline badge; DEMO outline badge in the corner; now playing as pulsing dot with "Live"; multi view with names; sport alert and match as glass pills; striped sport table; next episode glass card; technical info compact with monospace digits; update prompt as dialog; phone pages follow the phone setting; default background Tiefblau (done); status colours `#FF4D4F`, `#FFB020`, `#22C55E` (done).

### Change

| # | Item | Change | Why |
|---|------|--------|-----|
| 1 | `ListButton` primary (F1) | Focused primary = white fill, dark ink. At rest accent fill | One focus language |
| 2 | `ListButton` primary ink (F2) | Use `OnAccent`, not `DS.FocusInk` | Contrast on dark accents |
| 3 | `ListButton` radius (F3) | `RadiusPanel` 22 dp, delete `DS.RadiusButton` | No new radius |
| 4 | Body text (F7) | Inter 18 Regular, or add `inter_light` as an approved asset | No Light file in `res/font` |
| 5 | Small text (F10) | 15 sp semibold, swept per screen | Readable from 3 m |
| 6 | Seek bar (F8) | Time bubble by default, preview picture only with a data source | No thumbnails for most streams |
| 7 | Danger action (F9) | Red outline stays; data-removing actions get a confirm dialog | Protect user data |
| 8 | Status tokens (F11) | Remove `DS.Danger`; decide `LiveRed` versus `Error` | One red, one amber |

### Drop

- "Posters without title" (round 8): titles stay (F6).
- Active-tab dot (F12): no tab bar exists.
- Manrope and "Manrope + Inter" (F13): Outfit + Inter stays.
- "Channel info as glass card" (stored round 3): overruled, dark gradient stays.

## B. Text for docs/DESIGN.md

Replace in section 1 (Character), add after the focus bullet:

> The one main action of a screen may be filled with the accent colour at rest (first-start and Add playlist screens). It turns white when focused, like every other button. Text on it uses `OnAccent`.

Replace in section 2.2 (Type):

| Use | Decided |
|---|---|
| Font pair | **Outfit** for titles and headings, **Inter** for everything else. The user can still choose another font in the settings. No new font file. |
| Page title (detail pages) | Outfit 44 bold |
| Section header | Outfit 26 bold, no mark on the left, item count on the right |
| Body text | Inter 18 regular, white (Light only if `inter_light` is approved) |
| Small text | 15 sp semibold |

Delete the two Manrope bullets under the table. In section 5 (Logo) the wordmark line already says Inter Bold; keep it.

Replace in section 2.3 (Corner radius): remove the row for `RadiusButton`; add to the `RadiusPanel` row: "dialogs, toggle rows, row buttons".

Add to section 4.1:

| Component | Rest | Focus |
|---|---|---|
| Row button (`ListButton`) | Full width, 22 dp, glass fill; the main action of the screen in accent fill | white fill, dark ink |

Replace in section 4.2 the poster card line: "6 dp, 2:3, title (one line) and year under the poster. Continue watching uses the same poster."

Replace in section 4.5: "Loading: ring in accent for small areas. Loading screen at start: neon emblem turning slowly (12 s per turn, also with Motion off), wordmark beside it, one total count 'N entries loaded'."

Section 4.7: keep "Channel info when zapping: dark gradient as today". Change seek bar to: "thin bar with a time bubble; preview picture only where a source exists".

Section 8: delete the stale "Open" line and the "Today in code" columns once the stages are device tested. Remove the dead path `res/drawable/ic_brand_mark.png` from section 5.

## C. Next tasks (one per screen, each with its own approved plan)

1. T-140 follow-up: F1, F2, F3 on `ListButton` (small, three lines of code plus register entry).
2. Home screen, then Detail, Live TV, Settings, one task each (F10 sweep inside).
3. Player items (F8) only with a plan for the protected area.
