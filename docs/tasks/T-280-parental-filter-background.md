# T-280 – Parental control and the other list filters applied in the background (ANR 05)

## Goal

ANR 05 (Main app) shows `ParentalLogic.isAdult` under `PlaylistStore.getChannels`. The getter of `PlaylistStore.channels` re-filtered the whole list on the main thread whenever parental control or the broken-link state changed (only an "ignore" change already went to the background through `refilterLater`). With 56,632 channels that is two patterns per channel while a screen draws.

## Changes

- `PlaylistStore.kt`: every filter change goes through `refilterLater` (background, then switch). `refilterLater` now also remembers the list it filters (`pendingFor`), so a new list with the same filter state is filtered too. New `filteredAdult`: whether the kept list was made with parental control on. `baseVer` / `filteredBase` removed (no longer needed).
- `ListWorkLogic.kt`: `interim(...)` decides what the getter returns meanwhile.
- Test: `ParentalInterimTest.kt`.

## Decision: the safe way

While the background filter runs, the getter returns:

- the kept list, when it cannot show anything that must be hidden now: parental control switched off (the kept list is stricter), broken links or ignored groups changed (a broken or ignored title visible for a moment is no protection issue);
- an **empty list** right after parental control is switched on (or for a list the kept one does not belong to), until the filtered list is ready.

Reason: filtering only the visible rows would need a change in every screen that reads the list (Home rows, Live TV, categories, search, phone remote) and could still miss one; an empty list for a moment is one place, cannot leak an adult title, and the screens already handle an empty list. The empty moment happens only right after the switch, which is made in Settings > Parental control, not on the content screens.

## Not changed

`Parental.filter` / `ParentalLogic.isAdult` patterns, `homeSafe` on Home, private and hidden categories (`PrivateCats`, `HiddenCats`, applied by the screens, not here), stored data, prefs keys.

## Acceptance criteria

1. The getter never runs `shownOf` (the pass over the whole list) itself.
2. After parental control is switched on, no reader of `channels` gets an adult title (JVM model test with 60,000 channels).
3. After the background filter, the list equals the former synchronous result (JVM test).
4. Switching parental control off keeps the filtered list until the full one is ready.

## Risks

- For the moment after switching parental control on, `channels` is empty: `hasChannels` in `MainActivity` is false for that moment, so an open Search tab would close (the switch is made in Settings, so normally nothing is visible). Background jobs that read the list in that moment see it empty and run again when the list returns (their keys change).
- The getter is still read from background threads; its fields are `@Volatile` as before.

## Documentation

B-286 (marker, step), `docs/TESTING.md` T110, CHANGELOG, WORK_STATE. Register entries about parental control (B-018, B-019: PIN per profile) are not affected; there is no register entry for hidden or private categories that this touches.

## Test results

- `ParentalInterimTest` 3/3 with kotlinc 2.0.21 and JUnit 4.13.2 (`Item` stubbed). The getter itself needs Compose state: compiled by CI only.
- CI and checks: see WORK_STATE. Device: not tested.

## Status

Done in code, not device tested.
