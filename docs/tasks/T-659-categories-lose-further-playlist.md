# T-659: Categories page loses a further playlist after playback

Status: implemented, **not device tested**. Reported by the maintainer.

## Report

Two playlists ticked, categories page of Movies: a title of a subcategory is played. Back on the categories page only the main
playlist's categories are there. After a visit to Live TV and back, both are there again. Not reproduced a second time. The
further playlist had been added a few minutes before.

## Cause (found by reading the code)

`CategoriesScreen` kept a rebuilt request (other playlist choice, further playlist loaded) in its own state only, while
`MainActivity` kept the request the page had been opened with. A title page or the player takes the categories page off the
screen. On return it started from the old request and compared the playlists with those at the moment of return, so it did not
build again. A visit to another section drops the request, which is why the playlist came back.

## Fix

The request carries what it was built from (`CatReq.builtFor`); the page builds again when that differs, also right after a
return, and hands the result to `MainActivity`.

## Acceptance criteria

- Categories of all ticked playlists stay after a title page, a title list and the player.
- A playlist that finishes loading while something plays is on the page after Back.

## Affected files

`CategoriesScreen.kt`, `HomeScreen.kt`, `MainActivity.kt`, new `CatRebuildLogic.kt` and `CatRebuildLogicTest.kt`.

## Risks

- A playlist that changes while the page is left is now built in after Back; the list changes a moment after the page shows.
- Not covered: a further playlist that is not loaded at all for lack of memory stays ticked in the menu (the menu then shows a
  notice). That would also be missing in Live TV.

## Manual test steps (Fire TV or Android TV)

1. Two playlists, only the first ticked. Movies > Categories, tick the second on this page: its categories appear.
2. Open a category, a title, play it, Back until the categories page: both playlists' categories are still there.
3. The same with a subcategory of a folder ("DE ›") and with Series.
4. Untick the second playlist on the page, play a title, Back: only the first playlist's categories are shown.
5. Live TV and back to Movies > Categories: unchanged.

## Test results

- `testDebugUnitTest`: 4,847 tests, 0 failed, 3 skipped.
- behaviour-check, ui-check, focus-check, untranslated-check, protected-check: clean.
- **Not device tested.**
