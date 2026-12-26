# T-618 – Sports notifications obey "Live results" and switched-off leagues (audit S17-09, S17-10)

## Goal
The sports notifications and the score window ask ESPN only for what the user left switched on.

## Affected files
- `SportAlertLeagueLogic.kt` (new, pure logic), `SportAlerts.kt`, `SportAlertPlanLogic.kt`
- Tests: `SportAlertLeagueLogicTest` (new), `SportAlertPlanLogicTest`

## What changed
- S17-09: with "Live results" off the loop asks nothing and the score window closes. Reminders ("Remind me") still show.
- S17-10: a round asks the switched-on team leagues, the own league of each favorite team (also when switched off) and the
  leagues of picked games. In a switched-off league only teams at home there and picked games count. A change of the asked
  leagues starts a full round, so a league that is switched on counts at once.
- S17-10, second part (known from T-513): a league that does not answer is retried in the next rounds; after 3 failures in a
  row only every 5 minutes, unless a watched game in it runs or is near.

## Decisions (safer option)
- The own league of a favorite team stays asked, as the audit proposed and as "Mine" (hub and phone) already does: marking a
  team is an explicit choice, and alerts for it can be muted per team.
- No new UI text. Stored favorites, league choices and picked games are only read. `SportLeagues.init` now also runs from the
  alert loop; it is the same one-time default for later added competitions that the hub applies.

## Acceptance criteria
"Live results" off: no notification, no score window. Switched-off competition: no notification from it, except for a team
whose own league it is, or a picked game.

## Risks
- Cups and other competitions that are off (the later added ones are off by default) no longer notify for favorite teams of
  other leagues. The user switches the competition on. Visible change; needs a CHANGELOG line.
- After a network outage a league without a known game can be up to 5 minutes late.
- The settings hint "switched-off ... are not queried" does not mention the favorite team's own league.

## CHANGELOG
- Sports notifications and the score window stop while "Live results" is switched off.
- Sports notifications no longer come from switched-off competitions. The own league of a favorite team and picked games still
  count. Cups that are off by default must be switched on to get their notifications.
- A competition that does not answer is asked less often.

## Behaviour register
### B-918 No score requests from the sports notifications while "Live results" is off (T-618)
- Expected: no kick-off or score notification and no score window; reminders still show.
- Marker: `SportAlertLeagueLogic.asks(General.sportLive` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Steps: manual test 1.
- Status: **not device tested**. JVM `SportAlertLeagueLogicTest`.

### B-919 Switched-off competitions do not notify (T-618)
- Expected: only switched-on competitions, the own league of a favorite team and picked games notify.
- Marker: `val leagues = SportAlertLeagueLogic.leagues(` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Marker: `SportAlertLeagueLogic.favCounts(on, l.path,` in `app/src/main/java/com/ipvio/stream/SportAlerts.kt`
- Steps: manual tests 2 to 4.
- Status: **not device tested**. JVM `SportAlertLeagueLogicTest`.

### B-920 A competition that never answers is asked less often (T-618)
- Expected: after 3 failures in a row every 5 minutes; every round while a watched game runs or is near.
- Marker: `fails in 1 until QUICK_TRIES` in `app/src/main/java/com/ipvio/stream/SportAlertPlanLogic.kt`
- Steps: not testable by hand.
- Status: JVM `SportAlertPlanLogicTest`.

## Website
A page that describes sports notifications should say that they need "Live results" and that a competition must be switched on
(except the own league of a favorite team). No new error message.

## Manual test steps
1. Mark a team with a running game, "Score overlay" on. Switch "Live results" off: within a minute the window closes and no
   notification comes. Switch it on: it returns within a minute.
2. Switch off a competition in which a favorite team plays that is not its own league (e.g. a cup): no notification.
3. Switch it on: the notification comes (kick-off, goal).
4. Switch off the own league of a favorite team: its notifications still come. Pick a game of a switched-off competition in the
   game page: it shows in the score window.

## Test results
`./gradlew testDebugUnitTest assembleDebug`: successful, 4559 tests, 0 failures, 3 skipped. behaviour, ui, focus and
untranslated checks passed. Not run: device, live score data.

## Status
Done in code, not device tested.
