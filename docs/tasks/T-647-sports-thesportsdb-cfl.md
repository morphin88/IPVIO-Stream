# T-647 - Sports Hub: TheSportsDB and CFL as additional sources

## Status

Implemented (maintainer: all leagues, all sports, adapt the score alerts). **Android files not compiled, not device tested.**

Differences to the plan: team pages show last and next games for the new sources; TheSportsDB league pages use the last/next
addresses instead of eight single days; boxing card-round completion and racing results from free text are not ported.
Favorite teams saved without a league (channel page filter) get no alerts for the new sources.

Open: terms of use of TheSportsDB and CFL not read (hosts blocked here). Web search results (secondary, unverified) say an
app-store release needs a paid TheSportsDB key and that the free limit is 30 requests a minute.

## Goal

Competitions that the Sports Hub does not have today show up in it: CFL from the official CFL feeds, others from TheSportsDB.
ESPN leagues keep working unchanged.

Origin: VesperTV (https://github.com/NoXqc/VesperTV, GPL-3.0-only), commit `1700a86`, files `lib/services/cfl_source.dart`,
`lib/services/sports_db_source.dart`, `lib/models/sports.dart`. IPVIO is GPL-3.0; ported code names its origin.

## Sources

| Source | Addresses | Key |
|---|---|---|
| CFL | `cflscoreboard.cfl.ca/json/scoreboard/rounds.json`, `api.stats.cfl.ca/teams`, `api.stats.cfl.ca/standings/<year>` | none |
| TheSportsDB | `www.thesportsdb.com/api/v1/json/123/` (`eventsday`, `eventsround`, `eventsnextleague`, `lookuptable`) | shared public key `123` |

Neither was called from the assistant's environment (hosts not reachable). Terms of use: **unverified**.

Limits of the free TheSportsDB key (from VesperTV's comments, not measured by us): no live minute, no match statistics,
table with 5 rows, `eventsday` returns at most 3 games per league and day, HTTP 429 after about 10 quick requests.

## Findings in IPVIO

- `SportData.League.path` is the ESPN path and also the stored favorite value (`ipvio_sporthub`). New leagues need their own
  stable path (`sportsdb/<id>`, `cfl`) and a name that no existing league uses (`ipvio_sportleagues` stores names).
- ESPN addresses are built in `SportData.kt`, `SportLeague.kt` (standings, statistics, team, athlete, news), `SportMatch.kt`
  (summary) and `SportTable.kt`. Each needs a branch or must be skipped for the new leagues.
- `SportAlerts.kt` fetches **every** team league while favorite teams exist, including switched-off ones. With the new leagues
  this would exceed the TheSportsDB limit. It has to fetch only leagues that are switched on, or those of the favorites.
- `SportData.fetch` has no rate limit; `SportFeed` refreshes often.
- Error texts name ESPN ("ESPN antwortet gerade nicht. ...").

## Plan

1. **Source field and CFL.** `League` gets a source (ESPN default, CFL, TheSportsDB). CFL games and table; no statistics,
   team page, news or match summary. New `CflLogic.kt` (pure parsing) and `CflLogicTest`.
2. **TheSportsDB.** New `SportsDbLogic.kt` (parsing, rounds for capped days, rate-limit bucket) and `SportsDbLogicTest`;
   fetch with its own cache times and `Retry-After`; alert loop limited as above.
3. **Settings and texts.** New leagues appear in Settings > Sports Hub, switched off (`seed` 2 in `ipvio_sportleagues`,
   no key renamed). Neutral error text with all translations. FEATURES, ARCHITECTURE, DIAGRAMS, CHANGELOG, behaviour register.

## Decisions for the maintainer

- Which TheSportsDB leagues: all 56 VesperTV uses, or a selection.
- Leagues of sports without a chip (boxing, wrestling, darts, rugby, MotoGP): leave out first, or add new chips (new UI
  strings in all languages).

## Acceptance criteria

- With all new leagues off (default), no request goes to the new hosts and the Sports Hub behaves as before.
- A switched-on CFL or TheSportsDB league shows its games; a failed or limited source keeps the last data.
- Existing favorites and league switches survive the update.

## Risks

- Unofficial or free sources can change or stop without notice.
- The shared key is limited; many switched-on leagues load slowly.

## Test results

`SportsDbLogicTest` and `CflLogicTest`: 14/14 (kotlinc 2.0.21, JUnit 4.13.2). No Gradle, no device, no live call.
