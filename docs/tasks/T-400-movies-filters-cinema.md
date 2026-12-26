# T-400: Movies, Series, categories, filters, cinema view (feedback F4)

Status: implemented, checks run here, **not device tested**.

## Goal

From the first device test (`docs/redesign/FEEDBACK-1.md`, task F4, approved by the maintainer): "More info" in the Movies and
Series slideshow; three different card sizes; a category search field that keeps its size; a better year filter, and the
rating filter in the same pattern; quick settings and the trailer in the cinema view.

## Causes found

- **Card size:** `BillboardLogic.posterPerRow` forced 8 posters per row for "Normal" **and** "Large" on the start pages of the
  new home screen. Held upright, rounding also gave Normal and Large landscape cards the same count.
- **Category search:** the field was 300 x 50 design pixels, its button 190 x 42.

## Filter window: patterns weighed (impeccable shape)

1. Keys for every year plus number pads (the old popup): precise, but long and crowded.
2. **Chosen:** keys for periods and the newest years, "From" and "To" changed with Left and Right (held: faster), OK types a
   year. One year or decade is one press; 2020 to 2024 is "2020s" and two steps of "To".
3. A time line with two handles: compact, but a hidden mode (which handle moves) and imprecise with a remote.

Rating: one key per minimum (5 to 9 and up); the stored values are the same, so no half points.

## Changes

- `CardSizeLogic.kt` (new): one table of cards per row. Default `card_size` is now Normal (was Large), which looks the same on the
  new start page. Key, backup and reset are unchanged.
- `HomeScreen.kt`: "Mehr Infos" instead of "Zur Liste" in the slideshow.
- `CategoriesScreen.kt`: one size for the search button and field.
- `FilterWindows.kt`, `FilterRangeLogic.kt`, `DictT400.kt` (new); `BrowseScreen.kt`: both filters open a window. The filtering
  itself is unchanged.
- `QuickPages.kt`, `QuickPanelLogic.kt`: `TitleListQuickSettings` in the header of the title lists; "View" and "Titles per row"
  moved from the filter row into it (as on the category page since T-375).
- `DetailScreen.kt`, `TrailerPreview.kt`, `BrowseScreen.kt`: automatic trailer on the info page of the cinema view (the existing
  setting `trailer_preview`, no new one); "Play in app" there uses the player of the automatic trailer.

## For F5 (trailer)

- `DetailScreen.kt`: `trailerAsked` / `trailerRun` play the trailer through `TrailerPreview` (under the page) with
  `delayMs = 0`. It is used only when `embedded`. F5 should drop that condition so the full page, the series page and Discover
  do the same, and remove `TrailerDialog` where nothing else needs it.
- The automatic trailer still stops on every key press (`cursorStill`, T-349), also when the cursor only moves to "Stop
  trailer". An asked trailer does not. F5 has to make the automatic one end only by "Stop trailer" or Back (B-400 changes).
- The billboard of the start page has its own logic and was not touched.

## Other search fields that change size when they open (named for F6 and F10)

- Series page, "Jump to episode" (`DetailScreen.kt`, F6).
- Settings search (`SettingsHub.kt`, F10): a tall field, not a button that grows.
- Live TV (`LiveTab.kt`) and Sports teams (`SportMine.kt`) show the field directly; they were not changed here.

## Decisions

- Card size default is Normal, so people who never chose keep 8 posters on the start page; landscape cards of the classic view
  and Favorites become one per row denser for them.
- A choice in a filter window applies at once; the list behind is computed when the value rests (250 ms).
- The quick settings button is in the header of the grid and the cinema view (one screen).

## Impeccable

Critique (before): "Large" and "Normal" alike; a year popup with about twenty keys in four kinds; the search field jumping in
size; a cinema view without the view settings. Audit of the changed code and the pictures: found and fixed a count that stayed
on "…" when the new list equalled the old one, and "bis 2025" shown untranslated (existing). Polish: cursor moves to "Stop
trailer" when an asked trailer appears.

## Test results

See the end of the session report. Pictures (throwaway copy): Movies slideshow, the three card sizes, category search closed and
open, year and rating windows, cinema view with panel and info page with the trailer menu; weak device (year window, panel);
phone in landscape (categories, search open, both filter windows). **Not run:** trailer playback (demo titles have no trailer),
remote and touch on a device.

## Device test steps

See B-468 to B-471 in `docs/BEHAVIOUR-REGISTER.md`.
