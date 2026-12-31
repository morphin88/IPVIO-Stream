# T-658: phone remote back to its normal size

## Goal
Maintainer: the "Remote" tab looks compressed on the phone; make it normal size again.

## Cause
T-506 (first released in 1.6) capped the arrow pad by the screen height and shrank all parts below 900 and 700 CSS px of height.

## Change
`RemoteLogic.kt`: the T-506 size block is removed. The other parts of T-506 are unchanged.

## Acceptance criteria
Full-size parts on every phone height; short screens scroll.

## Risks
On short phones the lower rows need scrolling, which T-506 had avoided.

## Documentation
CHANGELOG, B-786, TESTING T537. Website: no page affected.

## Test results
See WORK_STATE.

## Status
Implemented, not device tested.
