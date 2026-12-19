# T-323 – Sports Hub: Back goes to the tab row first, not straight into the sidebar

Requested by the maintainer on 17 Dec 2026 during T-322 (same branch `claude/gifted-planck-togyk5`): "Pressing Back once
puts the focus straight into the sidebar instead of back up to the menu at the top."

## Goal

Back inside the Sports Hub goes up one level at a time, like Movies and Series (`HomeScreen.kt`, Back from the rows to
the tabs at the top, from there into the sidebar).

## Analysis

- The hub had no Back handling of its own. Home's handler (`HomeScreen.kt`, "Back goes up exactly one level") moves the
  focus to the sidebar for every tab except Home's own scroll-to-top case, so any Back in the hub content went straight to
  the sidebar.
- Pages (Match Center, league, team, player, Watch live) and the quick settings are dialogs with their own Back; they are
  not changed.

## Change

| File | Change |
|---|---|
| `SportHubLogic.kt` | `Back` and `back(hubFocused, inTabRow, pageOpen, quickOpen, allChannels)`: pure decision |
| `SportHub.kt` | focus tracking of the hub (`onFocusChanged` on the outer column and on the tab row) and a `BackHandler`: content -> chosen tab (`ContentFocus.req`, tried for a few frames); "All Sports channels" page -> back to the "Channels" tab first; tab row -> Home's handler (sidebar) as before |
| `SportHubLogicTest.kt` | 4 tests |

Not changed: the content's scroll position (the tab row sits above the scrolling content and is always visible; the lists
keep their position, as on a tab change), focus order, Home, Movies, Series, pages, stored settings.

## Acceptance criteria

1. Focus on a game in the Overview (also far down): Back -> the "Overview" tab is focused. Back again -> sidebar.
2. Same on every hub tab and on the sport bar.
3. "Channels" tab > "All Sports channels": Back -> the channel tab with its normal view, focus on the "Channels" tab.
4. Match Center or another page open: Back closes the page as before.

## Risks

- Order of Back handlers: the hub's handler is composed after Home's and so wins while enabled (Compose `BackHandler`);
  **not device tested**.
- The list stays scrolled down after Back; Down from the tab goes to the sport bar (T-230 focus choice), then into the list.

## Status

Done in code, **not device tested**. `SportHubLogicTest` 17/17 (kotlinc 2.0.21). Register B-378, TESTING T198, CHANGELOG.
