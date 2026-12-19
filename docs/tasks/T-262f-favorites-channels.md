# T-262f: Sports Hub Favorites and Channels (step 6 of T-262)

- **Status:** implemented, not device tested, not built. Branch `claude/t-262f-favorites-channels` (from `claude/t-262e-leagues-teams`). No pull request.
- **Plan:** `docs/tasks/T-262-sports-hub-layout-PLAN.md`, step 6. Draft: `docs/design/sports-hub/favorites.png` and `channels.png`. Approvals of the maintainer (16 Dec 2026): all plan decisions as recommended, D5 approved (see `WORK_STATE.md`).

## Goal

Favorites with large team cards, Channels with the sports channels that show something now and the upcoming broadcasts, both following the sport bar. Keep the Favorites sub-tabs; B-040 and B-252 must still pass.

## Changes

- `SportFilterLogic.kt`: `BAR_TABS` now `0..6`; pure helpers `outcome`, `scoreNumber`, `form`, `sameTeam`, `matchesSport`, `sportKeyOfCat`, `mentionsAny`, `progress`.
- `SportLeague.kt`: `HubFavorites` gets the sport bar and filters by sport; Teams sub-tab shows `FavTeamCard` (crest, name, position, form squares, live score or next game, details from `SportTeamData.fetch`, cached 2 minutes per team) and an "Add" card; new `FavNextRow`. Sub-tabs, "Live now" and "Latest results" are kept.
- `SportChannels.kt` (new): `HubChannels` with tiles and rows built from `SportWatch.slots` (the sports shows of the TV guide the hub already collects; the tagging per show runs off the main thread).
- `SportHub.kt`: tab 5 and 6 wiring; the Channels tab shows the new view, "All sports channels" switches to the unchanged `SportTab` (with a "Back" pill). Focus: the tab uses `ContentFocus.req` except while the old page is open (B-249 marker line changed).
- `DictT262f.kt` (new, 16 languages) and `DictT262fTest`; registered in `Lang.kt`.
- Tests: `SportFilterLogicTest` (20 new, 2 old assertions updated). Register B-355 (B-350, B-249 markers updated), TESTING T175, CHANGELOG, TRANSLATION-QUEUE.

## D5 items (second commit, approved by the maintainer)

- **Reminder** (B-356): `SportReminderLogic.kt` (pure: text format, toggle, cap 40, due 10 minutes before, stale after 30 minutes), `SportAlerts.kt` (`reminders`, `toggleReminder`, check at the top of the `run` loop; new key `reminders` in the existing file `ipvio_sportalerts`, nothing existing changed; the file is already in the backup list), `FRow` parameter `onMenu` (Menu key or long OK via `favKeys`, long press on touch via `tapOrHold`), bell marker in `ScheduleRow` and `LiveRow`, Menu on Schedule rows (not started games only) and on the Channels broadcast rows, key hint on the Schedule.
- **Hide results** (B-357): `SportHubPrefs.hideResults` (new key `hideResults` in `ipvio_sportset`), switch in Settings > Sports Hub, `scoreLine` and `TeamName` and the compact and normal match cards honour it, form squares on the Favorites cards are left out.
- **Left out on purpose:** "Remind me" on Live rows (Live lists running games only, so there is no kick-off to remind of; the bell still shows when a reminder was set earlier). Reminders do not jump to a channel for broadcasts (no game). The Match Center and the earlier channel page still show scores. The quick settings panel rows come with T-262h.
- Tests: `SportReminderLogicTest` (14), `SportFilterLogicTest` (3 more), `DictT262fTest` (15 rows). Register B-356, B-357, TESTING T176.

## Visible changes

- Favorites: team tiles became large cards; "Next" list is now rows with the channel count; the games list follows the sport bar.
- Channels: the first view is new (tiles and rows from the TV guide); the old page is one click away ("All sports channels").

## Gaps to the draft (none blocking)

- The draft shows "3 of 5 · Right: more" under "My teams"; ours keeps the title "My favorites" with the sub-tab chips.
- The "Add" card has a solid frame, the draft a dashed one (no dashed border in the design tokens).
- The draft's upcoming rows show a league and a game; ours show the sport and the guide show (the guide has no league). The bell in the draft rows is part of the D5 commit.
- Tile content is the guide show, not a game; the channel logo is not shown (text name, as in the draft's placeholder).

## Risks

- One `SportTeamData.fetch` (five requests) per visible card on a Fire TV Stick: bounded by the visible cards, cached; **unmeasured**.
- Back from the old channel page: the "Back" pill is removed on click, so the focus falls back to the default; **unverified**.
- Compose code not compiled (type errors possible).

## Test results

See `WORK_STATE.md` (T-262f entry). Device steps: B-355.
