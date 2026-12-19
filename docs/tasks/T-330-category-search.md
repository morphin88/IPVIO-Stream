# T-330 Category search in Movies and Series

- **Status:** Implemented on branch task/t-330-category-search, not device tested.
- **Dependencies:** T-329 (memory of subgroup must still work after a search).

## Goal
In Movies and Series > Categories, the search icon opens a search for categories, not the global search. A search field at the top of the Categories screen, like the one on the Home screen, lets the user search categories and subgroups.

## Decisions (made by the assistant, to confirm)
- The search matches **group names and subgroup names** (for example "Comedy" finds EN Comedy). It does **not** list titles (tiles) in this task.
- The placeholder text is **"Search category"** (English, see CLAUDE.md section 4).
- The field is wider than the magnifier icon and sits at the top of the Categories screen. The magnifier stays first.
- The global search stays available from the Home screen search and the main menu.

## Current behaviour
- The Categories screen has a search button that opens the global search.
- There is no search for categories.

## Affected files (to check)
- Categories screens for Movies and Series (`HomeScreen.kt`, `SearchScreen.kt`, `MainActivity.kt`).
- The search field component used on the Home screen (reuse, do not copy).
- A pure logic file for the matching (no Android imports) so it can be tested with JUnit.

## Acceptance criteria
- Search icon on the Categories screen opens the category search, not the global search.
- Typing filters groups and subgroups by name. Case-insensitive.
- Back from the search returns to the Categories screen with the previous state.
- A JUnit test for the matching logic in `app/src/test/java/com/ipvio/stream/`.
- UI text in English. German keys in `Dict*.kt` are not changed.

## Risks
- The search field is a UI change visible to users: approval needed (CLAUDE.md section 6). Design rules: `docs/DESIGN.md`, skill `/ui-system`.

## Test steps (maintainer)
1. Movies > Categories. Press the magnifier. The category search opens, placeholder "Search category".
2. Type "Comedy". EN Comedy must be listed. Open it.
3. Press Back. The Categories screen shows the previous state.
4. Home screen search still opens the global search.

## Documentation needed
`docs/BEHAVIOUR-REGISTER.md`, `docs/FEATURES.md`, CHANGELOG.

## Test results
- Not run.
