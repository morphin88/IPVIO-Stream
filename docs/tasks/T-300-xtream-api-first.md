# T-300 – Xtream logins load through the API first

**Status:** done in code (16 Dec 2026), **not device tested**, not compiled here (no Android SDK). Part of the chain `docs/tasks/CHAIN-weak-devices.md`; plan in `docs/tasks/T-298-weak-device-playlist-import.md`.

## Goal
An Xtream login loads movies, series placeholders and live channels from `player_api.php`; episodes come with `LazySeries` when a series is opened. The `get.php` list holds every episode (78 % of 1.83 M entries in the test list) and was the first choice.

## Files
- `XtreamFirstLogic.kt` (new, pure Kotlin): `wayFor`, `keepsListPath`, `markListAfterFallback`, `isRefusal`. KDoc names the VesperTV idea (`PlaylistManager._switchToXtream`, GPL-3.0-only); the code is a rewrite for IPVIO's address format, not a copy.
- `PlaylistStore.kt`: `download` chooses by `XtreamFirstLogic.wayFor`; new `apiFirst`, `downloadViaList` (the old get.php body, unchanged), `apiMarker`; `apiOrList` writes `false` instead of removing the key.
- `XtreamFirstLogicTest.kt` (new).

## Storage (existing key, new value, documented)
`xt_api_<key>`: `true` = API known good (as before). **New value `false`** = the API delivered an incomplete list and get.php worked; this login stays on get.php. **Missing key = API first** (before: get.php first). No key, file or backup name renamed or deleted. `reloadFromScratch` still removes the key (the login then tries the API first again).

## Decisions
1. **Missing key means API first**, no separate "first load" flag. Reason: one rule; existing logins without a key also move to the API at their next refresh (the intended effect for weak devices). Their stored list keeps its episode lines until then.
2. **Fallback to get.php on any API failure except a refused login and a cancel.** Reason: a provider whose API does not work must still load; a refused login is not repeated on get.php (some panels block an address after a few tries, same rule as R-14).
3. **`false` is written only when the API answered "incomplete" and get.php then worked, and no marker was set meanwhile.** Reason: a network error says nothing about the provider's API, so it is not remembered.
4. **An address with a parameter other than username, password, type, output stays on get.php** (VesperTV "nothing would be lost" check). Reason: the API cannot reproduce a filter.
5. **The streamed path (`XtreamPipe`, `PlaylistStore.streamed`) keeps its own condition (marker `true` + stored list).** Reason: smallest change; a first or unmarked load takes the file path through `downloadApi`, which already works. A later task may extend the pipe.
6. `apiOrList` writes `false` instead of removing the key. Reason: with "missing = API first" removing it would send the next load to the same incomplete API again.

## Acceptance (device)
Test list (T-134) loads with about 300,000 entries instead of 1.83 M; series open with episodes; "Newly added", Continue watching of an episode, episode downloads, phone remote as before; a provider with an incomplete API loads through get.php and the next load goes there directly.

## Risks
- Providers limiting API requests (T-273 semaphore applies). Features that read episodes from the stored list before a series is opened (Search for episode titles, Sports Hub, catch-up of series) were **not checked in code** (unverified); they already work for logins that were on the API path before.
- A stored list of a login that switches loses its episode lines (they come from `LazySeries`).

## Test results
- `XtreamFirstLogicTest` 8/8 (kotlinc 2.0.21 + JUnit 4.13.2, not Gradle). `PlaylistStore.kt` not compiled here.
- behaviour-check, english-check, protected-check, ui-check: see WORK_STATE.
