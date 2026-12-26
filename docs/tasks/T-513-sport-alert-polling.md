# T-513 – Sports notifications: ask only the leagues that matter

## Goal
Much less network traffic and parsing while a favorite team is marked, also during streaming. Notifications stay on time.

## Cause (performance audit, checked on `dev`)
`SportAlerts.run` asked every team league (39) every 30 to 60 s as soon as one favorite team was marked.

## Changes
`SportAlertPlanLogic`: full round every 30 minutes and after a change of favorites, picked games or day. In between: leagues with a
watched game that runs or starts within 15 minutes and leagues that did not answer in every round, leagues with another unfinished
watched game every 5 minutes.

## Not changed
Loop timing (30 s with a running game, else 60 s), reminders, delay, notification texts, stored settings.

## Risks
- A moved game of today is noticed within about 5 minutes. A game that is new in the list of a league without any watched game
  today is noticed with the next full round (up to 30 minutes).
- After a full round an unanswering league is asked every round until it answers (as before).

## Documentation
`CHANGELOG.md`, B-795.

## Test results
See the commit; Gradle unit tests and debug build. Not run: device, live score data.

## Device test
The sports notifications were not checked on a device.

## Status
Done in code, not device tested.
