# T-529 - Xtream: HTTP 403 of the API must not stop the load (issue #478)

## Goal
A playlist that loaded in 1.5.7 through `get.php` loads again when the provider refuses `player_api.php`.

## Cause (from the code; the reporter's provider is not known, so this is unverified for them)
T-300: API first. An HTTP 401/403 of the API produced "Zugang abgelehnt (403)", which `isRefusal` took for a refused login, so
`get.php` was never tried. The reporter's log of 23 Dec shows the 403 on playback, which T-508 covers; this task closes the second way to a 403.

## Affected files
`XtreamFirstLogic.kt`, `PlaylistStore.kt`.

## Acceptance criteria
API 401/403: one try of `get.php`; on success the login stays on `get.php`. `user_info` refusal: no second request.

## Risks
A panel that counts failed logins gets one more request for a really wrong password that is answered with HTTP 403 (as in 1.5.7).

## Documentation
CHANGELOG, B-811, T416.

## Test results
`XtreamFirstLogicTest` +1. Device: not tested.

## Status
Done in code.
