# T-608 - Other dead code

## Goal
Code without a caller is gone (audit S21-08, rest). No behaviour changes.

## Affected files
`SublistStore.kt`, `Dropdown.kt`, `DetailScreen.kt`, `BillboardSurface.kt`, `DiscoverScreenLogic.kt`, `IgnoredGroups.kt`,
`Parental.kt`, `Store.kt`, `TlsFallback.kt`, `TraktSignIn.kt`, `Ui.kt`, `Components.kt`.

## Removed
Each name was searched in main, tests, keep rules, the register and `docs/DESIGN.md`; none is a manifest component, a stored key
or a dictionary row. No test was removed.
- `SublistStore`: `upsert`, `exportFor`, `importFor`, `exportAll`, `importAll` (stored key and format unchanged)
- `screenCenter`, `bleedBottom`, `BillboardSurface.attached`, `DiscoverScreenLogic.SUGGESTIONS`, `IgnoredGroups.isIgnored` and
  `setMany`, `Parental.removePinFor`, `Langs.SUBS`, `AppSettings.setCardW` (the stored `card_w` is still read),
  `TlsFallback.downgradeUrl`, `TraktSignIn.cancel`, `DS.GoldSoft`, `DS.SpaceXs`, `DS.TouchMin`, `Tok.Lift`

Also (from T-590): the rating badge formats its number once per value, not at every recomposition.

## Kept
- `SectionHeader`, `AppSettings.styleValues`: named in `docs/DESIGN.md`.
- `DiscoverStore.isOn`: belongs to a decision that is still open (D3).
- `LangTagLogic.PSEUDO`: a comment in `CatalogModeLogic.kt` refers to it.
- `normCached`, `keysCached`, `hasData` (`SportData.kt`): already gone.
- Names of the S21-08 list in files of other tasks.

## Acceptance criteria
Compiles, all tests pass.

## Documentation
None (no register marker changed).

## Test results
`testDebugUnitTest` 4453, 0 failures, 2 skipped; `assembleDebug` built; all check scripts pass. Not device tested.

## Status
Done.

## Texts for the shared files

### CHANGELOG.md
- Internal: unused code removed.

### docs/tasks/WORK_STATE.md
- T-608 (B-888 not used, T488): unused code removed; no register entry.
