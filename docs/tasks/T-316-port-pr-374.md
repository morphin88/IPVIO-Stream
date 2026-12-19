# T-316 - Port of PR #374: additional playlists follow their own refresh plan (#217)

**Status:** done in code (16 Dec 2026), **not device tested**, Android files not compiled here (CI compiles them). Chain 2 row 8; plan in `docs/tasks/CHAIN-weak-devices-2.md`. Source: pull request #374, ported by hand because it conflicts with this branch. The pull request is untouched.

## Goal
Reported path (issue 217): an automatic refresh of the main playlist also downloaded a cached additional playlist set to "Manual only". Each additional playlist is judged by its own effective plan at the start and in the background job. Explicit Reload and missing-cache recovery stay. T-241 diagnostics stay.

## Files
- `PlaylistRefreshLogic.kt`: `otherDue` takes an inherited plan and the launch start; new `automaticDue`.
- `PlaylistRefresh.kt`: `lastForExtra`, `markForExtra` (per-playlist time `t_<key>` for every downloaded additional list; `markFor` uses it).
- `PlaylistStore.kt`: `refreshOthersDue(c, launchStartedAt)` walks all other lists; `refreshOtherNow` and `loadExtra` mark the time; `load`/`loadInner` get `scheduled`; both automatic `loadExtras(network=true)` calls become `network = !startup && !scheduled`.
- `MainActivity.kt`: launch time passed to `refreshOthersDue`.
- `Updater.kt`: worker main check through `automaticDue`; no extra downloads right after the main cache refresh (done by `refreshOthersDue`).
- `PlaylistRefreshLogicTest.kt`: PR tests plus three more.

## Decisions
1. **Kept from the PR:** all logic above. The old behaviour of lists with an own plan is unchanged.
2. **Both `loadExtras(network = true)` sites changed** (the PR knew one; this branch has a second, "list unchanged since the last load", T-303). Without the second, a due main refresh with an unchanged list would still download "Manual only" lists.
3. **Left out: `PlaylistStore.refreshError == null` in the worker success check.** Not needed for #217 and a behaviour change of when the main list counts as refreshed.
4. **Left out: PR documentation** (its T-261 file, register, WORK_STATE lines): ID clash. Own IDs: T-316, B-326, TESTING T153.
5. **Side effect to note (from the PR):** the background job no longer starts the main list's plan when it is "At every start" (it did before, on any hourly wake-up caused by another list's plan). "At every start" now means the start only.
6. **Data safety:** new values only under the existing prefs key pattern `t_<key>` in the existing refresh file, written also for lists without own plan. No key renamed or removed; older versions ignore them. `PlaylistRefresh.clear` still removes it.
7. Baseline for lists without a time stamp: modification time of the stored `.m3u.gz` (as in the PR), so an existing install does not download every shown list at the first start after the update.

## Acceptance
- JVM: `PlaylistRefreshLogicTest` 14/14 (kotlinc 2.0.21 + JUnit 4.13.2: `SettingsLogic.kt`, `PlaylistRefreshLogic.kt`).
- Device: register B-326.

## Risks
`PlaylistStore.kt`, `MainActivity.kt`, `Updater.kt` not compiled here. A shown list with the general plan "At every start" is downloaded once per start (via the start pass) instead of with every main load; reload by hand still downloads all.
