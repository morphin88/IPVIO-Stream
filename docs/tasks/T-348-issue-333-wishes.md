# T-348 Issue #333: wishes of the user and their status

- **Status:** part done (bell, B-399). The rest is **planned, not implemented**: each item is a feature or a larger change and needs the maintainer's approval (CLAUDE.md section 6 and 7).
- **Source:** GitHub issue #333 (user "mickael613"). The maintainer answered on 11 Dec and 17 Dec 2026.

| Wish | Status | Notes |
|---|---|---|
| New episodes of favorite series (bell) | done in T-348 (B-399) | Cause: episodes of unopened Xtream series were never read, so the check skipped them. Needs a device test with the user's four series (Dexter: Resurrection, Only Murders in the Building, Tulsa King, Scrubs). |
| Long-press menu on movies and series (favorite, watchlist, watched, details) | reported as done by the maintainer | Not reviewed in this task. |
| Loading indicator for the sort "Last modified" | open | The sort loads the provider's dates first and keeps the old order on screen without any indicator. Needs: a visible state (text or line) while the order is computed. Load time: measure first. |
| Tabs in Favorites (All, Live TV, Movies, Series), last tab remembered | open, maintainer agreed | Change of the favorites screen. Needs a plan: where the tab state is kept (per profile), focus order on the TV. |
| Search adapts to the current section (Favorites, Watchlist, Movies, Series) with a global option | open, maintainer agreed | Search scope per screen; needs a plan for the search screen and the TV focus. |
| Group movie versions (4K, Dolby Vision, Full HD, HD) under one title with a version menu on Play | open, the maintainer keeps it open | Large: needs the merging of titles (not reliable yet, per maintainer) plus a choice on Play in the player core. Not a small change. |

**Next step:** the maintainer chooses the order. Suggested: (1) the loading indicator for the sort (small), (2) the tabs in Favorites, (3) the scoped search, (4) version grouping as its own plan.
