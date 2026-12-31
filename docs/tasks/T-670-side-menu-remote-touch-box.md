# T-670 Side menu cannot be reached with the remote (issue #591)

- Goal: since 1.6 the side menu can be reached with the remote again on the reporter's box (Formuler, Xtream).
- Cause (reproduced): on a device without the Leanback feature but with a touchscreen the app uses the touch layout (`MobilePrefs.isMobile`). Since T-394 (1.6) the closed bar there is built differently from the open one (`Sidebar.kt`, `rail`). A remote gave an entry the cursor, the bar opened, the entry was replaced, and the cursor fell back to the first element of the page: the search field. Every area with the side menu was affected.
- Not proven: that the reporter's box is counted as touch. The symptom matches exactly, and on the TV layout the menu works in the same run. No diagnostics report was sent.
- Fix: on touch the bar does not open on focus (`TouchLayoutLogic.barOpens`), as T-394 intended ("nothing opens the bar on touch").
- Affected files: `Sidebar.kt`, `TouchLayoutLogic.kt`, `TouchLayoutLogicTest.kt`, docs.
- Acceptance criteria: B-1000.
- Risks: phone or tablet with a keyboard or remote: the bar no longer opens on focus there (it replaced the focused entry, so it could not be used).
- Documentation: `CHANGELOG.md`, `BEHAVIOUR-REGISTER.md` (B-1000, marker of B-293), `TESTING.md` T560. Website: no page describes this problem or a workaround, so no row in `WEBSITE.md`.
- Test results: all unit tests with Gradle: 4,874 run, 0 failed, 3 skipped. A temporary Robolectric test drove the app with sample titles (not committed, it needs new dependencies): before the fix Left from Home jumped to the search field in the touch layout and 1.5.8 did not; after the fix the menu is reached from Home, Live TV, Movies, Series, Sports, Favorites, My list, History, Search and Settings. Downloads could not be judged there (no element with the cursor, also on the TV layout). **Not device tested.**
- Open: whether such boxes should get the TV layout (not part of this task).
- Status: implemented, pull request into `dev`.
