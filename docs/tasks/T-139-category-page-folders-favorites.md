# T-139 – Movies and Series category page: folder focus, folder heading, favorite categories, hint

Status: written on `claude/bold-wozniak-dzicyo` (6 Dec 2026), **not compiled, not device tested**.

## Goal (maintainer request)

1. Opening a folder ("ES  ›") on the category page must put the focus on the first category of the folder. Before, the focus fell to the sidebar (it opened) and the list kept the old scroll position.
2. The heading names the open folder: "Movies · Categories · ES".
3. Favorite categories for Movies and Series, like in Live TV: hold OK on a category > "Add to favorites"; favorites stand at the very top, newest first, with a star.
4. A hint at the top right, as in Live TV: "Hold OK = favorite category" (existing text).

## Affected files

`CategoriesScreen.kt` (focus after a folder change, `key(title)` around the list, heading, hint, favorites in the menu and the row), new `VodCatFavs.kt` (store `ipvio_vodcatfavs`, key `c`, lines `area|name`), new `CatFavLogic.kt` (pure), `Backup.kt` (new name added to `NAMES`; nothing renamed), test `CatFavLogicTest.kt`.

## Risks

- Live-sync of favorite categories (as for Live TV, `ipvio_catfavs`) is not done: the new store is local to the device and the profile (backup includes it).
- Favorites stand before "Recently watched" and "My list" (literal reading of "very top"); easy to swap.
- Only the list view has the menu (tiles have no long OK), so the hint is shown for the list view only.
- Compose focus timing: the first row is requested after up to 6 frames; **unverified** on the device.

## Test results

Not run (no Android SDK or Kotlin compiler here). Manual steps: behaviour B-094, B-095.
