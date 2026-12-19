# T-337 – Xtream: fall back to the API when get.php does not answer (issue #282)

Continues pull request #287 (branch `claude/fix-282-xtream-reset-fallback`, closed without merge).

## Goal
An Xtream account whose `get.php` resets the connection but whose `player_api.php` works must load through the API.

## Scope after T-300
Since T-300 a login asks the API first, so the case of #282 (a normal login, working API, resetting get.php) no longer reaches
get.php. This change covers the get.php path that remains: addresses with further parameters, logins stored as
`xt_api_<key>` = false, and the get.php attempt after the API failed.

## Cause (read in code, before T-300)
`downloadList` calls `cl.execute()` without catching `IOException`. The Xtream branch of `download` caught only `PlaylistError` and
`IncompleteDownload`, so a reset escaped, never reached `apiInstead`, and `downloadWithRetry` repeated get.php three times.

## Change
- `PlaylistStore.kt`: `downloadViaList` (before T-300: the Xtream branch of `download`) also catches `IOException` and calls `apiInstead` when
  `PlaylistLogic.apiAfterNoData` says so. `downloadList` records whether it has part of the list (`lastHasData`: bytes
  received now, or kept from an earlier attempt for resume). `apiInstead` takes `first: Exception`, so the original
  error is rethrown if the API fails too.
- `PlaylistLogic.kt`: `apiAfterNoData`. False once part of the list is there (a cut list is still retried and resumed),
  when the server cannot be reached or its certificate is refused, and when the storage is full.
- Difference to #287: #287 switched to the API on every `IOException`, also in the middle of a list.
- Cancel: `apiInstead` checks `cancelled()` first and throws `CancellationException`.
- Marker `xt_api_<key>`: set only after the API succeeds.

## Risks / open
- `lastHasData` is a field shared by all downloads, the same pattern as `lastUnsized`.
- A provider that sends a few bytes and then resets every time is not covered (the retry with resume stays).
- One reset of get.php while the API works pins the login to the API (as already happens after an HTTP error).
- A connect timeout also tries the API once per attempt, so an unreachable server takes longer to report.
- `apiOrList` has the same uncaught `IOException` on its get.php fallback; out of scope.

## Test results

After merging `dev` with T-300 (2026-12-18):

- `./gradlew testDebugUnitTest assembleDebug`: build successful, 2661 tests, 0 failures, 2 skipped.
- Android TV emulator, fake provider whose get.php resets without an answer:
  - plain get.php address: the list loaded through the API; get.php was not requested (T-300).
  - get.php address with one extra parameter: get.php was requested and reset, then the list loaded through the API.
- With an extra parameter the API list replaces the filtered get.php list and the login stays on the API (an HTTP error
  from get.php already behaves like this).
- When the API failed first, the fallback asks the same API once more.

The runs below were made before the merge, on code without T-300.

- `./gradlew testDebugUnitTest assembleDebug` (2026-12-13): build successful, 1794 tests, 0 failures, 2 skipped. Both new tests passed.
- `behaviour-check.sh`: 760 markers, 0 missing. `protected-check.sh`: no change in protected identifiers.
- Android TV emulator (API 34), debug build, against local test servers (Xtream login added as a get.php address, clean
  app data for each case):
  - get.php reset without an answer: the list loaded through the API (live, movies, series).
  - get.php sends 200 and headers, then resets without a byte: the list loaded through the API.
  - get.php resets halfway through the list: the app asked for get.php again with a `Range` header, completed the list
    and did not load it through the API.
  - After the first case, later reloads did not request get.php again.
  - `dev` without this change, reset without an answer: get.php was requested three times, no list was loaded and the
    add screen came back. This reproduces #282.
- Phone, real provider (2026-12-13, the reporter of #282): the debug build loaded the list on a phone where 1.5.7 does
  not load it. The Diagnostics log was not checked.
- Not tested: a physical TV or Fire TV.
