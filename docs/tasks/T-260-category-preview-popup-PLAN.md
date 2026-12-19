# T-260: Long OK preview popup for titles in the Movies and Series category grid (PLAN, not approved)

- **Status:** approved in part (trailer after 2 s, detail-page buttons, series play from episode 1 or resume point). Implemented on branch claude/t-260-category-preview-plan, not device tested. Register B-268, TESTING T90.
- **Decisions made during implementation:** scope is the Categories grid of Movies and Series (`CategoriesScreen.kt`). Series "Gesehen" opens the detail page (the season/series choice stays there). Movie "Extern" uses the title's own address. "Herunterladen" and "Aus Zuletzt geschaut entfernen" are not in the popup yet. Focus after closing is not restored to the same card (**open**).
- **Depends on:** nothing. Reuses `TrailerPreview` (`Billboard.kt`) and the detail data (`Meta`).

## Goal

On the Categories page of Movies and Series, a long OK (and a long press on touch) on a title opens a preview popup over the current page. The page stays where it is. The popup shows the main facts and all action buttons, and plays the trailer.

## Facts from the code (origin/dev)

- Movie and series grid cards (`RowPosterCard`, `HomeParts.kt`) have **no long OK action** today. A long OK on them does nothing, so there is no existing action to conflict with.
- Live cards (`LiveCard`, `Components.kt`) toggle a favourite on long OK. They stay as they are.
- `TrailerPreview` and the trailer delay (2 s, then behind the picture) already exist on the home billboard. The trailer key comes from `m?.trailerKey` in the TMDB metadata.
- On the detail page, trailers open in an external app (`openTrailer`). The popup would play them inside the page.
- Overlay rule in `docs/DESIGN.md` 4.4: dialog is glass, 22 dp, centred. Focus is white, scale 1.04, 160 ms ease out, no overshoot, no shadow.
- The app is built **without material3** (CLAUDE.md section 1). The Material 3 rules in the generated design context do not apply here.

## Design direction (impeccable, mode: Operate)

Remote-first app UI at 3 m. Precision and restraint, not decoration.

- **Layout:** glass panel, centred over the dimmed page, about 60 % of the width. Left: poster. Right: title, year, runtime, quality, genres; rating row as text (IMDb, Rotten Tomatoes, as on the detail page, T-240); description, 4 lines; then the buttons.
- **Trailer:** plays in the top part of the panel, 16:9, after a 2 s delay on the focused title (same rule as the home billboard). Stops when the popup closes. Sound behaviour follows the app's trailer setting (to check).
- **Buttons:** Play, Trailer, Favourite, Watched, Details. Same labels as the detail page, English column of the dictionaries.
- **Open animation:** fade in and scale from 0.96 to 1.0 in 160 ms, ease out, no overshoot. Close: reverse, 160 ms. Respect a reduce-motion setting if the app has one (to check).
- **Focus:** on open, focus goes to Play. Back closes the popup and returns focus to the same card. White focus, no glow.

## Interaction

- Long OK on a title: open. Back: close.
- Touch: long press opens, tap outside closes. Buttons at least 48 dp (`docs/DESIGN.md` 4.8).
- Moving the focus inside the popup does not restart the trailer.

## Affected files (planned)

- `CategoriesScreen.kt` or `BrowseScreen.kt`: the grid card gets the long OK and opens the popup.
- New `TitlePreview.kt`: the popup composable.
- New `TitlePreviewLogic.kt`: pure state logic (open or close, focus target, trailer delay), without Android. JVM test `TitlePreviewLogicTest`.
- Dictionaries: new texts, English column, German key (CLAUDE.md section 4).
- `docs/BEHAVIOUR-REGISTER.md`: new entry with markers and device steps. `docs/TESTING.md`, `CHANGELOG.md`.

## Risks

- **Memory on 1 GB devices:** a second trailer player next to the page. Check `Mem.kt`. Reuse the home billboard player, do not create a new one per card.
- **Stalker and Xtream metadata:** many playlists have no trailer key and no description. The popup needs empty states.
- **Focus restore** on Back must return to the same card.
- **Trailer start on every focus change** would load many streams. The 2 s delay and "only the focused title" rule limit this.
- Not device tested here. The maintainer tests on Android TV or Fire TV.

## Questions for approval (recommendations in brackets)

1. Trailer start: after 2 s like the home billboard [yes], or at once?
2. Scope: Categories grid of Movies and Series only, as described [yes], or also the other browse grids?
3. Button set: Play, Trailer, Favourite, Watched, Details [yes]. Is there a separate watchlist in the app? (unverified; not found in the code I read)

## Test steps (after implementation, for the maintainer)

1. Movies > Categories > a category: long OK on a title. The popup opens with a fade and scale, the page stays.
2. After about 2 s the trailer plays in the popup. Moving within the buttons does not restart it.
3. Back: popup closes, focus returns to the same card.
4. Series: same steps. A title without trailer or description shows the empty state.
5. Touch: long press opens, tap outside closes.
