# T-732: The open categories page takes over new genres by itself

Status: implemented, **not device tested**. Reported by a user after adding a playlist: the automatic genres appeared only after
changing the screen. Approved by the maintainer.

## Cause

The categories page shows a fixed copy of what was there when it opened. Only another playlist choice built it again. Home takes
genre progress over, but only while it is visible itself. "New info" in an open title list sorted the same titles again.

## Change

- The request of the page carries the step of the genre detection, the step of the smart collections and the list it was made
  from (`CatReq.made`). While these are behind, the page is built again: after 8 s without a key, at most every 45 s (as Home).
  A page without any genre yet: after 3 s without a key, at most every 10 s. Not while a playlist loads or the cursor is on a poster.
- With provider categories chosen, only a reloaded playlist counts.
- Selection and cursor follow the category by its name. When it is gone, the row in its place is selected.
- An open title list still changes only on "New info · refresh". It then reads its category again (`BrowseReq.from`); a provider
  category only after a reload of the playlist.

## Affected files

`CategoriesScreen.kt`, `BrowseScreen.kt`, `HomeScreen.kt`, `MainActivity.kt`, `CatRebuildLogic.kt`, `CatRebuildLogicTest.kt`.

## Risks and limits

- Each rebuild sorts all titles once in the background, as Home does. Not measured on a weak device.
- Anime and Kids categories are not built again while open. Favorites, watchlist and search lists have no category to read again.
- While the cursor rests on a poster the page does not change.
- `BrowseScreen.kt` is also changed by pull request #652.

## Manual test steps (Fire TV or Android TV)

1. Add a playlist without known genres. Open Movies > Categories at once, choose "Auto genres", leave the remote alone: categories
   appear within about a quarter of a minute after the first titles are recognised.
2. Put the cursor on a category in the middle, wait a minute: numbers and rows change, the cursor stays on the same category.
3. Keep pressing Up/Down for a minute: nothing changes meanwhile.
4. Move onto a poster and wait a minute: nothing moves. Back to the category, wait 8 s: it is up to date.
5. The same as step 2 with the tile view.
6. Open a genre, wait for "New info · refresh", press it: "Reloading …", then more titles than before, cursor on the first.
7. Switch to provider categories: nothing changes while genres are detected. Open a folder, wait: it stays open.
8. Type into the search of the page, wait: the text and the result stay.
9. Reload the playlist from another device or by the timer while the page is open: new categories come in by themselves.

## Test results

- `testDebugUnitTest`: 5,108 tests, 0 failed, 3 skipped. behaviour-check, ui-check, focus-check, untranslated-check, protected-check: clean.
- No APK and no Android Lint run here. **Not device tested.**
