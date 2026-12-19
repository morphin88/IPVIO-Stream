# T-263: Sports Hub compile review (before the first Android Studio build)

- **Status:** review done, 3 real defects and 2 safety guards fixed, **not built, not device tested**. Branch `claude/t-262h-quick-settings` (all T-262a to T-262h steps). No pull request.
- **Approval:** maintainer, in the task text: fixes needed for this task are approved; no questions.

## Goal

Find and fix compile errors and obvious runtime errors in the code of T-262a to T-262h before the first Gradle build. No Gradle, no Android SDK and no Compose libraries are available here (`dl.google.com` is blocked), so the check is a line-by-line review against the real definitions plus pure-Kotlin tests.

## Affected files (diff against `1d22c54f`, 22 files in `app/src/main`)

Reviewed hunk by hunk: `SportBar.kt`, `SportUi.kt`, `SportHub.kt`, `SportLeague.kt`, `SportChannels.kt`, `SportArchive.kt`, `SportQuick.kt`, `SportSettings.kt`, `SportAlerts.kt`, `SportHubPrefs.kt`, `Epg.kt`, `HomeScreen.kt`, `Lang.kt` and the pure files (`SportFilterLogic`, `SportQuickLogic`, `SportArchiveLogic`, `SportReminderLogic`, `SportHubLogic`, `DictT262*`).

## Method

1. Every call into existing code was checked against its definition (parameter names, order, defaults, visibility, nullability): `FilterPill`, `DropdownPill` (with `FIcon.Year`, `FIcon.Grid`), `HeroButton`, `ToggleRow`, `SelectRow`, `PillButton`, `EmptyState`/`HubEmpty`, `TopTab`, `Text` (`raw`), `Field` (`height`), `LogoTile`, `HubCardBox`, `FRow`, `TeamLogo`, `MatchStatus`, `Badge`, `AppIcon`, `AIcon` members (Star, StarOutline, Play, Bell, Eye, EyeOff, Sliders, Catchup, History, Left, Caret), `DS` tokens (Gold, Success, Error, RadiusBadge, ProgressHeight, PageX, Line, Hairline), `Tok.GlassStrong`, `Catchup`, `EpgFull.get`, `AppNav.archiveShow`, `SportWatch`, `SportLogic`, `SportData`, `SportHubFavs`, `SportAlerts`, `SettingsNav`, `focusSoon`, `FocusSwapLogic.waitMs`, `trackFocus`, `favKeys`, `tapOrHold`. All callers of changed signatures (`MatchCard`, `DateSelector`, `FRow`, the hub tab functions) were checked.
2. `when` over `HubPage` (five subclasses, all covered) and over `SportQuickLogic.Row` (seven, all covered).
3. Keys of `LazyRow` and `LazyColumn` items, focus requesters used by `focusProperties`, composable calls inside non-composable lambdas, smart casts on delegated state.
4. kotlinc 2.0.21 (from `/opt/gradle-8.14.3/lib`): the pure files and their tests compiled and ran: `SportFilterLogicTest`, `SportQuickLogicTest`, `SportArchiveLogicTest`, `SportReminderLogicTest`, `SportHubLogicTest`, `DictT262Test`, `DictT262fTest`, `DictT262gTest`, `DictT262hTest`: **138 tests, all passed**. The Compose files were run through kotlinc for syntax: no syntax error is reported (about 5,000 unresolved-symbol messages are the expected noise without Compose and Android jars and were ignored).

## Fixed

| File | Defect | Fix |
|---|---|---|
| `SportBar.kt` | Local `fun mod(...)` called `Modifier.trackFocus(...)`, a `@Composable` function, from a non-composable local function: compile error "@Composable invocations can only happen from the context of a @Composable function". | `@Composable fun mod(...)` (a local composable function is allowed; it is called only inside composable `item`/`items` lambdas). |
| `SportLeague.kt` (Leagues tab) | `if (cond) { t -> ... } else null` parses the braces as the block of the `if`, so `t ->` is a syntax error. | The lambda is parenthesised and typed: `if (cond) ({ t: SportData.Team -> ...; Unit }) else null`. |
| `SportHub.kt` (tab bar) | `focusProperties { down = sportReq }` was set on every tab that uses the sport bar, but while "Live results" is off (non-Channels tabs) only the empty notice is composed, so `sportReq` is not attached and Down from a tab would hit an unattached requester. | The `down` rule is set only when the bar is composed: `(General.sportLive \|\| tab == 6)`. |
| `SportHub.kt` (Live) | Row keys `"g" + game.key` were not guaranteed unique (the feed list is not de-duplicated, other tabs use `distinctBy`); a duplicate key crashes `LazyColumn`. | `current(feed.games).distinctBy { it.key }`. |
| `SportChannels.kt` | Keys `"u" + channelId + "|" + start` of "Upcoming broadcasts" can repeat when the guide lists a show twice. | `distinctBy` on the same key before `take(30)`. |

## Checked and found correct (no change)

Signatures and named arguments of every call listed above; `produceState` with `return@produceState`; `return@Column` early exits; `repeat(per - row.size) { Spacer(Modifier.weight(1f)) }` inside a `Row` scope; `DateSelector` uses `weight` only in the non-scrolling variant (a `weight` inside `horizontalScroll` would crash); `FRow` with `onMenu` (`favKeys` + `tapOrHold`); `SportQuickSettings` focus request is wrapped in `runCatching` inside `focusSoon`, so an unattached or non-focusable wrapper cannot crash; `cycleDelay` loop in the panel ends (the delay is always in `DELAYS`).

## Still unverified (needs Android Studio)

- Any type error that only the Compose compiler can find (inference of `if`/`when` branches as Unit, smart casts in `when` conditions of `HubArchive`, `HubTeams`, `HubLeagues`, overload resolution of `items(...)` with destructured lambdas).
- Compose runtime behaviour: focus path, `focusRequester` on the wrapper `Box` of the quick settings panel, widths of the grids, `horizontalScroll` day chips with the dropdown popup.
- `FavTeamCard`, `HubArchive`, `HubChannels` against real data (no network here).
- Guide cost of the Archive tab, unmeasured.

## Test steps for the maintainer

1. Build in Android Studio. Send the first error list; most likely places are `SportArchive.kt`, `SportQuick.kt`, `SportLeague.kt`, `SportChannels.kt`.
2. Open the Sports Hub: every tab (Overview, Live, Schedule, Archive, Leagues, Teams, Favorites, Channels); press Down from the tab bar on each: focus lands on the chosen chip of the sport bar. With "Live results" off in Settings, Down from a tab must not crash.
3. Live tab with several leagues running: no crash while scrolling; Leagues tab: OK on a table row opens the Team Center (only for team sports).
4. Channels tab: "Upcoming broadcasts" list scrolls without crash; Menu key sets a reminder.
5. Quick settings button: panel opens, first row has the focus, Back closes it.
