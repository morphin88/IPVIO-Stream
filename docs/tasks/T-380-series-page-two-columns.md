# T-380 – Series page on TV: two columns

## Goal
Take the layout of the maintainer's reference screen for the series page (info and buttons left, seasons and episodes right). Layout only, not the colours. No button may be removed.

## Affected files
- `DetailScreen.kt`: `twoCol` flag; the old buttons moved into local lambdas (`playBtns`, `listFavBtns`, `trailerBtns`, `pickDlBtns`, `watchedBtn`, `vodHistBtns`) so the one-column page and the new page use the same code; the episodes area moved into `epPane` / `episodesBody` (used in the header item when `twoCol`, otherwise as its own list item as before); `EpisodeRow(compact)`; `SeasonEntry(horizontal)`; `ActionRow(wrap)`.
- `DetailTouchLogic.kt` (`twoColumn`), `DetailTouchLogicTest.kt`.
- `docs/BEHAVIOUR-REGISTER.md` (B-433, marker of B-139 updated to `epPaneIdx`), `CHANGELOG.md`, `docs/design/series-detail-sketch*.{html,png}` (the draft).

## Buttons (all kept)
Row 1: Play or Continue + From start, My list, Add to favorites / Favorite, Watched, Show more. Row 2 (behind "Show more"): Trailer (and its menu), External, Pick episodes, Download season, Remove from Recently watched, "Stop trailer" while the held trailer can resume. "Stop trailer" while a trailer plays stays in row 1. No new German text: "Mehr anzeigen" and "Weniger" already exist in the dictionaries.

## Risks
- Not compiled, not seen on a device. Focus order between the left column, the season chips and the episodes is by geometry (Up on the first episode goes to the active season chip when there is no "Jump to episode" button).
- Cast and similar-titles rows are in the left column (compact: `CastRow` / `SimilarRow` / `PersonCard` got `compact`). Whether everything fits on one 1080p screen is **unverified**; if the left column is taller than the screen, the page scrolls.
- The trailer is only started while the focus is on the left column, so it does not cover the episode panel.

## Not changed
Phone and tablet layout, the movie page, the embedded category preview, the player, stored data and keys, the phone-remote routes.

## Pass 3: the target image is the spec (`docs/design/series-detail-target.webp`)

The maintainer said the first two passes did not match; this pass compares the code with the target image line by line.
Measurements were taken from the 1344 x 756 image and converted to design pixels (x 1.234, design width 1658).

### Changed
- `DetailScreen.kt`:
  - Kicker row: only "Series" on the two-column page; the quality and a foreign language code moved into the meta chips.
  - Title 64 with line height 70; meta chips with a quality chip (`MediaProbeLogic.qualityChip`: playlist qualities low to high, else the file quality, then codec, HDR, most audio channels); the probe line shows only audio and subtitles (`MediaProbeLogic.tracksLine`). The file is read once (`rememberProbe`).
  - Description 18 / line height 28, 3 lines, "+ Read more" as before.
  - Buttons 46 design pixels high (was 40); "Show more" has a three-dot icon (`AIcon.More`).
  - The hairline moved below the playback options pill and the director chips, right above "Cast".
  - Framed series picture at the top right (640 x 360 design pixels, 12 from the top, about 145 from the right edge, `RadiusCard`, `GlassLine` frame); the full-screen picture behind is dimmed (`Bg` at 62 %).
  - Season pills: 17, padding 19 / 10 (height about 42 design pixels, as in the image).
  - Episode panel: 24 design pixels taller, so it runs past the bottom edge.
  - "Up next" band: filled "UP NEXT" label in capitals (existing key "Als Nächstes"), title on one line over the full width, picture 250 x 140 with the length, IMDb + length chip + date, 3 lines of text, white "WATCH NOW" pill.
  - "Episodes (N)" (existing key "Episoden") and "Jump to episode" (always on this page, chevron after the text, height 36). Focus: Up on the first episode reaches the pill by position; Up on the pill goes to the band, or to the shown season without a band.
  - Compact episode rows: picture 106 x 60, "E1 · title" (18), second line with length, IMDb, download state and, on focus, the long-OK hint (fixed row height), chevron at the right, hairline between rows; the watched mark is the check icon only.
- `HomeParts.kt`: with `LocalPillButtons` (this page only) `HeroButton` has less side padding (0.42 h instead of 0.6 h) and `DetailPill` is a pill.
- `CastUi.kt`: compact rows: more space above "Cast" and around the circles and posters, to match the vertical positions of the image.
- `MediaProbe.kt`: `rememberProbe(url)` shared by `ProbeLine` and the quality chip. `MediaProbeLogic.kt`: `qualityChip`, `tracksLine`. `AppIcons.kt`: `AIcon.More`.

### Still different from the image, and why
- No "View all" next to "Cast": the app has no screen with the full cast. Left out.
- The IMDb rating is text ("IMDb 9.0"), not the yellow IMDb logo: DESIGN.md 4.2 / T-214 (no brand logos, no yellow badge).
- Button labels are the existing dictionary texts: "Add to favorites" / "Favorite", "Show more" (the image says "Favorite" and "More"); no new keys.
- Episode titles in the rows read "E1 · title" for every row (the image mixes "S1 · E1:" and "E2 ·").
- Lengths read "25 Min" (existing pattern of the episode badges), not "25 min".
- The season row is cut at the panel edge without the fade and "···" of the image.
- The title font is the app font (Outfit / chosen font), not the image's font; Manrope is still open in DESIGN.md.
- Whether the first button row fits on one line is **unverified**: with "Continue · S1 · Episode 3" and "From start" it wraps to a second line (FlowRow), it is never cut off.
- Positions are computed from the image, not measured on a device.

### Checks (pass 3)
- `MediaProbeLogicTest` 17/17 with kotlinc 2.0.21 outside Gradle (stub for `qualityName`).
- `ui-check.sh`: 0 entries over baseline. `behaviour-check.sh`: 1377 markers, 2 missing (`LiveRecoverLogic.kt` / `PlayerScreen.kt`, from other commits, not T-380). `protected-check.sh`: only the existing T-361 entries. `english-check.sh`: only translation keys. `untranslated-check.py`: 0 findings.
- Not run: Gradle, Android compile, device.

## Status
Pass 3 done in code, **not compiled, not device tested**.
