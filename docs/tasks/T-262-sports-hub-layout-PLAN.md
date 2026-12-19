# T-262: Sports Hub new layout (PLAN, layout approved, implementation not started)

- **Status:** step 1 (T-262a) implemented on branch claude/relaxed-fermi-dslro4, see `T-262a-tab-bar-and-sport-bar.md`, not device tested; step 2 (T-262b, Overview) implemented, see `T-262b-overview.md`, not device tested; step 3 (T-262c, Live) implemented, see `T-262c-live.md`, not device tested; steps 4 to 8 not started. Layout approved by the maintainer on 16 Dec 2026 from a clickable draft (design canvas "Sports Hub layout draft" on claude.ai, owned by the maintainer; ask the maintainer for a share link). Implementation not started. Open decisions D1 to D5 below must be answered before the steps that depend on them.
- **For:** a contributor who implements the steps one pull request at a time, into `dev` (CLAUDE.md section 16).
- **Depends on:** nothing. Step 7 (Archive) needs its own analysis first.
- **Protected areas touched:** SharedPreferences `ipvio_sportset` (stored tab indices, step 1), UI strings (new keys only, steps 1 to 7). Player and IPTV core: not touched, except the catch-up start in step 7 (separate approval).

## 1. Goal

Rebuild the look of the Sports Hub tab by tab after the approved draft. **Layout only.** Colours, fonts and the focus style stay as they are in `docs/DESIGN.md` (white focus, accent green as a marker, Outfit and Inter, `DS` tokens).

What users get:

1. One **sport bar** under the tabs, the same on every tab (All, Football, Basketball, … with the number of games), plus a **Favorites only** switch. It replaces the separate sport dropdowns.
2. A shorter, denser **Overview** that scrolls: a smaller featured game with "Your games today" beside it, compact live cards (4 per row), your leagues, coming up, today's results.
3. **Live** as a flat table (league, home, score, away, minute, channel).
4. **Schedule** with a row of day chips instead of the date stepper.
5. **Leagues** as a logo grid with the standings table beside it.
6. **Teams** as a crest grid with search and a league filter.
7. **Favorites** with large team cards (position, last five results, next game or live score).
8. **Channels** filtered by the sport bar and Favorites only.
9. Two new things: an **Archive** tab (finished games on channels with catch-up) and a **Quick settings** panel behind a button in the tab bar.

## 2. Facts from the code (dev, 16 Dec 2026)

Read before you start. Line numbers are from `origin/dev` 4fdd07d and will move.

| Fact | Where |
|---|---|
| Tabs are `HUB_TABS` (7 entries) with `HUB_ICONS`; content is chosen by the index `0..6` in `when (tab)` | `SportHub.kt` (`HUB_TABS`, `SportHub()`) |
| The start tab and the hidden tabs are stored **as indices** in `ipvio_sportset` (`start`, `hidden`) | `SportHubPrefs.kt`, `SportHubLogic.kt` (`TAB_COUNT = 7`, `encode`, `decode`, `visible`, `resolve`) |
| Settings > Sports Hub > "Sports Hub tabs" lists the tab names by index | `SportSettings.kt` (`names`) |
| The chosen sport lives only in memory for the session (`HubMemory.sport`), used by Live and Schedule; `goTab(t, sport)` sets it | `SportHub.kt` (`HubMemory`, `HubCtx.goTab`) |
| Live has its own sport dropdown, competition dropdown and a favourites-only star (local state) | `SportHub.kt` (`HubLive`) |
| Schedule uses `DateStepper` (range -7..14) and `SportDropdown` | `SportHub.kt` (`HubSchedule`), `SportUi.kt` |
| A chip row for dates already exists and is unused by the hub: `DateSelector` | `SportUi.kt` |
| A pill row for sports already exists: `SportFilter` (with counts, hides sports without games) | `SportUi.kt` |
| Overview sections today: featured game, Live now, Coming up, Today's results, Popular leagues, Sports, news row (`HubNewsRow`), stale-data note | `SportHub.kt` (`HubOverview`, `buildOverview`) |
| Leagues tab today: one logo row per sport | `SportLeague.kt` (`HubLeagues`) |
| Teams tab today: league pills, My teams, all teams of the league in rows of 7 | `SportLeague.kt` (`HubTeams`) |
| Favorites tab today: sub-tabs (Teams, Competitions, Players, Sports), then live, next and results | `SportLeague.kt` (`HubFavorites`) |
| Channels tab is the older sports page `SportTab` with its own focus target (`channelTabReq`) | `SportTab.kt`, `SportHub.kt` |
| Favourites: `SportHubFavs` (`ipvio_sporthub`: leagues `l`, sports `s`, teams `t`, players `p`), `isFavGame` | `SportLeague.kt` |
| Team Center data has standing, record, next and last games, roster, stats | `SportLeague.kt` (`TeamCenterPage`) |
| There is **no reminder for a single game** today; alerts are for favourite teams (kick-off and goals) | `SportAlerts.kt`, `SportSettings.kt` |
| The sports code does **not** read catch-up archives today | grep `archive`, `catchup` in `Sport*.kt`: no hit |
| Shared controls used across the whole app: `FilterPill`, `DropdownPill` (`Dropdown.kt`), `HeroButton` (`HomeParts.kt`), `TopTab` (`TopTab.kt`) | |
| JVM tests that exist for the hub: `SportHubLogicTest`, `SportWatchLogicTest`, `SportMatchLogicTest`, `SportAlertMuteLogicTest`, `SportTouchLogicTest`, `SportSlotsTest` | `app/src/test/java/com/ipvio/stream/` |

## 3. Decisions the maintainer must make

| ID | Question | Recommendation |
|---|---|---|
| D1 | The draft uses **6 dp corners** on buttons, chips and filters ("no round buttons"). `docs/DESIGN.md` 2.3 says full pills. `FilterPill`, `DropdownPill` and `HeroButton` are used in the whole app. Change the rule app-wide, or only in the hub? | App-wide, as its own task after this plan (one `DESIGN.md` change, one token `RadiusControl`, shared components updated once). In this plan the hub uses the shared components as they are, so the hub does not look different from the rest. |
| D2 | Sport bar and Favorites only: remember for the session only (as `HubMemory.sport` today) or store them? | Session only. No storage change, no risk to user data. |
| D3 | Overview: the draft has no "Sports" row and no news row. Removing them removes features (CLAUDE.md section 6). | Drop the "Sports" row (the sport bar replaces it). Keep the news row at the end of the page. |
| D4 | Live: the draft shows a flat list with the league in each row; today the list is grouped by competition with headers. | Flat list as in the draft, same sort order as today (favourites, popularity, competition, start). |
| D5 | New features: Archive tab (step 7), per-game reminder ("Remind me" and the bell marker, step 4), "Hide results" switch (steps 7 and 8). | Approve one at a time. Step 7 starts with an analysis only. |

## 4. Steps (one pull request each, in this order)

Every step: German key plus English column for new strings (never change an existing key); `DS` tokens only (`.claude/scripts/ui-check.sh`); white focus, scale 1.04; register entry; CHANGELOG line; JVM test for new pure logic in a `*Logic.kt` file; device test steps in the pull request.

### Step 1: tab bar and sport bar (T-262a)

- **Tab order on screen:** Overview, Live, Schedule, Archive, Leagues, Teams, Favorites, Channels, then the quick settings button at the right end.
- **Storage rule (protected):** the stored indices must keep their meaning. Keep `0..6` as they are and give Archive the **new index 7**. Add a display order (for example `SportHubLogic.ORDER = listOf(0, 1, 2, 7, 3, 4, 5, 6)`) and raise `TAB_COUNT` to 8. `decode` already drops unknown indices, so old installs keep their start tab and hidden tabs. Until step 7 ships, keep index 7 hidden (not in `visible`), so step 1 ships without an empty tab.
- **Sport bar:** a row under the tabs with All and each sport that has games today, each with its count, plus "Favorites only" at the right. Base it on `SportFilter`. The chosen sport is `HubMemory.sport` (D2); add `HubMemory.favOnly`. Every tab reads both (steps 2 to 8 wire them in; in step 1 Live and Schedule switch over and lose their own sport dropdown and star).
- **Focus:** Down from a tab goes to the chosen sport chip (not the nearest one; same pattern as `tabChoice` in T-230). Up from the sport bar goes to the chosen tab. Down from the sport bar goes to the first element of the tab content. Left and right stay in the row.
- **Quick settings button:** icon only (`AIcon` line icon), white fill on focus. It opens the panel from step 8; until then it opens Settings > Sports Hub.
- **Logic and test:** `SportHubLogic` (order, visible with index 7) and a new pure `SportFilterLogic.kt` (`games filtered by sport and favourites only`, counts per sport). Extend `SportHubLogicTest`; add `SportFilterLogicTest`.
- **Register:** update B-133 (tabs) and B-249 (tab memory); new entry for the sport bar (focus path, counts, session memory).

### Step 2: Overview (T-262b)

Order from top: featured game (left, about two thirds) with "Your games today" (right, three rows: minute or start time, match, score or league; from `SportHubFavs.isFavGame` on the feed), Live now (4 compact cards per row: league and minute in the first line, two team lines with score), Your leagues (favourite leagues with "N live · N today"; without favourite leagues: the popular leagues as today), Coming up (3 rows: time, league, match, channel count), Today's results (4 compact cards), news row (D3).

- Featured game keeps `featured()` and its order. Smaller crests (72 dp design units), one primary button "Watch live" and the secondary "Match Center".
- Compact card: a variant of `MatchCard` (parameter, not a copy).
- All data comes from `buildOverview` (off the main thread as today); add the new lists there.
- Sport bar and Favorites only filter every section.
- **Test:** pure helpers for "your games today" and the league counts in `SportFilterLogic.kt`.
- **Register:** new entry "Overview sections and order"; B-017 must still pass.

### Step 3: Live (T-262c)

- Row: league (logo and name), home name and crest, score centred, away crest and name, minute in an outline badge, channel count with a play icon or "no channel". Row height about 56 design units. OK on the row keeps `hub.select` (live with channel: play; otherwise Match Center).
- Above the list: title with the number of live games and the competition dropdown (kept). The sport dropdown and the star are gone (step 1).
- Key hints at the bottom (grey, dividers): OK, long OK, Menu.
- **Register:** new entry; D4.

### Step 4: Schedule (T-262d)

- Day chips: Yesterday, Today, Tomorrow, then weekday names, plus a calendar button that opens the full range (-7..14). Reuse `DateSelector` (chips) and keep `HubMemory.day`.
- Heading with the full date, then rows: kick-off time, league, home – away with crests, channel count.
- The bell marker and "Remind me" on the Menu key are a **new feature** (D5). Without approval, leave them out.
- **Register:** update the date entry; B-017 (games appear as each league answers) must still pass.

### Step 5: Leagues and Teams (T-262e)

- Leagues: left a grid of the top leagues of the chosen sport (4 per row, logo and name, favourite mark), below it the other competitions as chips; right the standings of the chosen league with a league dropdown (striped rows, as in `docs/DESIGN.md` 4.6). OK on a tile opens the League Center as today; OK on a table row opens the Team Center.
- Teams: search field (line style, the phone keyboard works as on other search fields), league dropdown, crest grid with 6 per row and a favourite mark. Favourites first as today.
- Both follow the sport bar.
- **Register:** new entries for both.

### Step 6: Favorites and Channels (T-262f)

- Favorites: large team cards, 3 per row plus an "Add" tile (opens Teams): crest and name; position and league; last five results as small squares (W green, L red, D grey, letters from the dictionary); next game, or LIVE with minute and score. Below: next games of your teams and leagues. Data: `SportHubFavs` plus the Team Center data (standing, last games). **Unverified:** whether one standings request per favourite league is fast enough on a Fire TV Stick; measure and cache per session.
- The sub-tabs (Teams, Competitions, Players, Sports) must stay reachable; place them under the cards or as a row of chips (do not remove them, CLAUDE.md section 6).
- Channels: tiles of the sports channels that show a game now (channel name or logo, current show, time, progress line), then upcoming broadcasts. Both follow the sport bar and Favorites only. Keep `SportTab` behaviour (assign a channel by hand, B-040 matching).
- **Register:** new entries; B-040 and B-252 must still pass.

### Step 7: Archive (T-262g, analysis first)

- **Analysis only** in the first pull request: can a finished game be matched to a guide entry on a channel that has catch-up (Xtream `tv_archive`, Stalker archive), with start and end time? Which code starts catch-up today (Live TV guide)? Report a yes or no per provider type. This touches the IPTV core: plan and approval before any code.
- If yes: list of finished games of today and the last days (day chips), only games whose channel has an archive, an outline badge "Archive" (`docs/DESIGN.md` 4.6), OK starts the show from the beginning. "Hide results" (D5) shows "– : –" instead of the score.

### Step 8: Quick settings panel (T-262h)

- A side panel on the right (glass, focus on the first row, Back closes it). Rows reuse `ToggleRow` and `SelectRow` and the existing settings: alerts for your teams' games, delay, score overlay position, start tab. Then "All Sports Hub settings" (opens Settings > Sports Hub).
- New rows only after approval (D5): reminder before games you marked, hide results.
- **Register:** new entry.

## 5. Acceptance criteria (every step)

- The screen matches the approved draft in layout; colours, type and focus follow `docs/DESIGN.md`.
- Remote only: every element is reachable with the D-pad, Back closes pages and panels, focus returns to where it was (B-249).
- Touch (tablet, phone): every control at least 48 real dp (`touchMin`, `tapOrHold`, `docs/DESIGN.md` 4.8).
- No stored key or value changes meaning; old installs keep start tab, hidden tabs and favourites.
- `ui-check.sh`, `behaviour-check.sh`, `english-check.sh`, `protected-check.sh origin/dev` are clean.
- New strings: German key plus English column, and the other languages through `docs/tasks/TRANSLATION-QUEUE.md`.

## 6. Risks

| Risk | Mitigation |
|---|---|
| Stored tab indices shift and users lose their start tab | New tab gets index 7; display order separate; JVM test for old values |
| Focus jumps between tab bar, sport bar and content | One requester per row as in T-230; device test on Fire TV |
| More data on the Overview slows weak devices | All lists in `buildOverview` off the main thread; no new network requests in step 2 |
| Favorites cards need standings per league | Cache per session; show the card without position while loading |
| Archive depends on provider data | Analysis first (step 7) |
| Removing the Sports row or sub-tabs removes features | D3; sub-tabs stay |

## 7. Test steps for the maintainer (per step, on Fire TV and one phone)

1. Open the Sports Hub from the sidebar: focus lands on the chosen tab.
2. Down: the chosen sport chip gets the focus; pick Football: every tab shows football only; Favorites only: only games of your teams and leagues.
3. Back from a game started in the hub returns to the same tab and element.
4. Settings > Sports Hub > "Sports Hub tabs": hide a tab, restart the app: it stays hidden; the start tab is the one chosen before the update.
5. Per step: the entries of `docs/BEHAVIOUR-REGISTER.md` named in that step.

## 8. Test results

None yet. Nothing implemented. Checks in this planning session: code reading only; no Gradle, no device.
