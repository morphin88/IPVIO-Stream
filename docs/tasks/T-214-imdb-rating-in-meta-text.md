# T-214 – IMDb rating inside the meta text instead of a yellow badge (finding F4 of the T-212 plan)

## Goal
DESIGN.md 4.2 decided "Rating: inside the meta text, with a divider (no badge)". The code still draws a filled yellow IMDb badge (`DS.ImdbYellow`), the loudest block on the home banner and on the detail page after the picture. Bring the rating in line with DESIGN.md. Source: `docs/design/issue-300-themes-plan.md`, section 2, F4.

## Changes
- `app/src/main/java/com/ipvio/stream/HomeParts.kt` (`ScoreRow`, line 164): IMDb rating as text in the meta line ("IMDb 7.4" in the meta text colour, divider like the other meta parts) instead of black text on yellow. Callers: `HomeParts.kt:147`, `:846`, `:861` (banner, cards, detail header).
- `app/src/main/java/com/ipvio/stream/DetailScreen.kt` (episode row, line 900): same for the episode IMDb badge; keep the order with quality and runtime.
- `app/src/main/java/com/ipvio/stream/Ui.kt`: remove `DS.ImdbYellow` if no use is left.
- Rotten Tomatoes (tomato icon + percent) and the MDBList line (T-210) stay as they are.

## Not changed
SharedPreferences names and keys, stored files and cache formats (rating data and the metadata cache are untouched), backup keys, manifest, phone routes, UI strings and dictionary keys, player and IPTV core.

## Acceptance criteria
1. Home banner (Big preview and Classic), cards with ratings, detail header and episode rows show the IMDb rating as text in the meta line, with no yellow fill.
2. The rating value and the "IMDb" prefix are unchanged; titles without an IMDb rating still show the TMDB rating with a star.
3. No new `Color(0x…)` outside `Ui.kt`, `Look.kt`, `Brand.kt`; `ui-check.sh` shows no new entry.
4. The meta line does not wrap on a 1080p TV for a title with year, genre, runtime and both ratings (device check).

## Risks
- Visible change for every user; some users may scan for the yellow mark.
- The IMDb logo colour is a recognisable mark; text-only is less eye-catching (this is the intent of DESIGN.md 4.2).

## Documentation
`docs/DESIGN.md` section 8 (status), `CHANGELOG.md` line under Unreleased, `docs/design/issue-300-themes-plan.md` (F4 resolved).

## Test results
- JVM tests: none for this change (Composable layout only); the style tests still pass (28/28, kotlinc 2.0.21).
- Gradle build / CI: runs on PR #303.
- ui-check: 0 over baseline. behaviour-check: no new missing marker.
- Device test (TV, Fire TV): not run; steps in register B-212.

## Implementation (10 Dec 2026, maintainer: "start T-214")
- `HomeParts.kt` `ScoreRow`: "IMDb x.x" as white bold text at the row's size (like the Rotten Tomatoes value) instead of black on yellow; the meta line already puts a divider before the score row. Covers the banner meta line, `PosterInfo` and `PreviewInfo`.
- `DetailScreen.kt` episode row: "IMDb x.x" as text, 15 sp semibold, `Tok.TextMid` (brighter when the row is focused). The TMDB fallback (`RatingBadge`) and the runtime badge stay.
- `Ui.kt`: `DS.ImdbYellow` removed (no use left).
- Docs: `docs/DESIGN.md` 4.2 and section 8, register B-212, CHANGELOG, plan (F4 resolved).
- Done in PR #303 with the other follow-up tasks of the styles plan.

## Status
Approved by the maintainer (10 Dec 2026) and implemented. Not device tested.
