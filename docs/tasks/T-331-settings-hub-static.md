# T-331 Settings hub stays still after returning from a sub-page

- **Status:** Planned. Not started.
- **Dependencies:** none.

## Goal
The Settings hub (tiles Playback, Content, Account, System, ...) is always shown from the top. It must not keep the scroll position of a sub-page.

## Current behaviour (user report)
- Open Settings > Audio & Subtitles, scroll to the bottom ("Reset this page").
- Press Back. The hub is scrolled down. The user has to scroll up to see the full hub.

## Affected files (to check)
- `app/src/main/java/com/ipvio/stream/SettingsHub.kt`
- `app/src/main/java/com/ipvio/stream/SettingsTabs.kt`
- Any `rememberScrollState` / `LazyListState` that is kept across the sub-page (`SettingsNav`).

## Acceptance criteria
- After Back from any sub-page, the hub shows its first tile at the top, with all tabs visible.
- The hub does not scroll (the tile layout stays as it is on a 75-inch screen).

## Risks
- Focus position must stay correct after Back (focus memory is a separate behaviour). See the behaviour register before changing focus code.

## Test steps (maintainer)
1. Settings > Audio & Subtitles. Scroll to the bottom. Press Back.
2. The hub must show the top tiles, unscrolled.
3. Repeat with two other sub-pages, including one with a long list.
4. Check that focus lands on the tile that was opened.

## Documentation needed
`docs/BEHAVIOUR-REGISTER.md`, CHANGELOG.

## Test results
- Not run.
