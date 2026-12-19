# T-275e: Menu area "Discover", screen shell, no-key and off states

- **Status:** implemented on branch `claude/t-275-discover` (own commit, no pull request, on request). **Not device tested.**
- **Parent:** T-275 IPVIO Discover. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`, sections 2, 4, 6, 7, 8, 11. Previous steps: `T-275ab-discover-logic-and-store.md`, `T-275c-discover-pool.md`, `T-275d-discover-settings.md`.
- **Depends on:** T-275d (`DiscoverSettingsLogic.effectiveOn`, `menuOff`, `SettingsNav.DISCOVER`). Used by T-275f (picker and results replace the ready state of `DiscoverScreen`; `DiscoverPool.release()` on leaving), T-275g (first-run intro).

## Goal

Plan section 7, row e: menu area 13 "Discover" (`MenuLogic.COUNT` 14) without breaking stored menus, `MENU_LABELS`, a route in `MainActivity.kt` to `DiscoverScreen.kt` (shell only): header with a "Settings" pill to Settings > Discover, state "no TMDB key" with a button to Settings > API keys, state "off" with "Turn on". Visibility per D3/D4. Light: nothing at app start, no pool build.

## Decisions taken here (please confirm)

- **"Off = hidden" is a gate on top of `menu_hidden`, not an entry in `DEFAULT_HIDDEN`.** How the menu works today (`Store.kt` `AppSettings.init`): `menu_hidden` is read with `DEFAULT_HIDDEN` only as the default of a missing key; existing installs got new hidden areas through one-time `menu_ver` steps (EPG v2, Archive v3). Putting 13 into `DEFAULT_HIDDEN` would need a `menu_ver` 4 step that writes `menu_hidden` (stored data), and it would contradict D3 (existing users with a key get Discover on, entry visible). Instead `DiscoverMenuLogic.entry(on, menuOff)` decides SHOWN / DIMMED / GONE and the sidebar drops the entry when GONE (`DiscoverMenuLogic.gate`). `menu_order`, `menu_hidden` and `menu_ver` are not written and not renamed; the user can still hide or move Discover under Settings > Menu.
- **Place in the menu:** in front of "Settings", for new installs (`DEFAULT_ORDER`) and for stored orders (`parseOrder` already inserts new ids >= EPG in front of Settings). Same place for everyone; the maintainer may want it higher for new installs.
- **No key wins over "off":** `DiscoverMenuLogic.screen` shows "No TMDB key" whenever no key works (acceptance criterion 1), "Discover is off" only with a working key. A stored "on" without a key keeps the entry visible, so the user finds the key hint.
- **Ready state of the shell:** header plus the empty-state picture with "Discover" / "Suggestions by mood and time" (existing texts). T-275f replaces it with the picker.

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/MenuLogic.kt` | `COUNT` 14, `DISCOVER = 13`, in `DEFAULT_ORDER` in front of Settings; `DEFAULT_HIDDEN` unchanged |
| `app/src/main/java/com/ipvio/stream/DiscoverMenuLogic.kt` | new, no Android imports: `entry`, `gate`, `screen`, the five new texts and the three reused keys |
| `app/src/main/java/com/ipvio/stream/DiscoverScreen.kt` | new: `DiscoverGate` (version counter so the sidebar and the screen read `ipvio_discover` again after a switch), `discoverEntry(ctx)`, `DiscoverScreen` (header, `SmallPill` "Settings", `EmptyState` for no key / off / ready, own `Sidebar` as on the Downloads tab) |
| `app/src/main/java/com/ipvio/stream/Sidebar.kt` | gate on the visible list (read again on switch change, profile or tab), dimmed `SideItem` (faint icon and text, "Off" when open), icon 13 (outline sparkle) |
| `app/src/main/java/com/ipvio/stream/Store.kt` | `MENU_LABELS` + "Discover" (a name, not translated) |
| `app/src/main/java/com/ipvio/stream/MainActivity.kt` | 14th list state, route `tab == MenuLogic.DISCOVER`, screen name "Discover" for the timer, `homeIsBase(discover = …)` |
| `app/src/main/java/com/ipvio/stream/HomeKeepLogic.kt` | `homeIsBase` gets `discover: Boolean = false` |
| `app/src/main/java/com/ipvio/stream/SettingsHub.kt` | `SettingsNav.API_KEYS = 11` (used in the `when` and by the screen) |
| `app/src/main/java/com/ipvio/stream/DiscoverSettingsPage.kt` | calls `DiscoverGate.changed()` after each switch |
| `app/src/main/java/com/ipvio/stream/DictT275.kt` | 5 new rows in all 15 languages |
| tests | new `DiscoverMenuLogicTest` (9); `CoreLogicTest`, `Round17Test` (menu lists with 13), `HomeKeepLogicTest`, `DiscoverSettingsLogicTest` (orphan-row check knows the T-275e rows) |
| docs | `TESTING.md` T164, `BEHAVIOUR-REGISTER.md` B-364 (and B-213 marker moved to the extended line), `CHANGELOG.md`, `WORK_STATE.md` |

## Stored data

Nothing new, nothing renamed. `menu_order` / `menu_hidden` / `menu_ver` are only read as before; a stored order without 13 gets it in front of Settings when read (already the rule of `parseOrder`, now tested with real old values). "Turn on" writes the existing key `on` of `ipvio_discover` through `DiscoverStore.setFlag`. `Backup.NAMES` unchanged (T-275h).

## English labels (for docs and release notes)

Menu entry "Discover" (dimmed: "Off"); header "Discover" / "Suggestions by mood and time"; pill "Settings"; "No TMDB key" / "With a TMDB key, Discover suggests movies and series from your playlist. Without a key, Discover sends no requests." / "Add a TMDB key"; "Discover is off" / "When on, Discover suggests titles from your playlist that fit your mood and time. What Discover has learned is kept." / "Turn on".

## Design (ui-system, Impeccable Operate)

Only existing parts: `SmallPill` (DESIGN 4.1 secondary button), `EmptyState` with ghost posters (4.5 Empty) and its action button, `Sidebar`/`SideItem` (4.6 Sidebar, white focus), `Tok.TextHi`/`Tok.TextLow`, `dpx`/`spx`. The dimmed entry keeps the white focus; at rest it uses `Tok.TextLow`. No new colour, radius or token. Hard cut (`screenEnter` as the other areas). The design brief (plan section 4) was applied as written; no design interview was held in this chained session.

## Acceptance criteria

1. Stored menu orders stay valid; Discover appears in front of Settings. Met (`DiscoverMenuLogicTest`, menu tests).
2. Entry shown when on, hidden when off, dimmed with "Off" when the user chose it. Met in logic (tested) and code; not run on a device.
3. Header "Settings" opens Settings > Discover; no key → "Add a TMDB key" to Settings > API keys; off → "Turn on". Met in code; not run on a device.
4. Every new text in all 15 languages. Met (test, pre-release translation check).
5. Light: no work at app start; the sidebar reads one small preferences file only when a switch, the profile or the tab changes; the screen starts no request and no pool. Met in code.

## Test results

- JVM (kotlinc 2.0.21, JUnit 4.13.2): `DiscoverMenuLogicTest` 9/9, `HomeKeepLogicTest` 3/3, menu tests of `CoreLogicTest` + `Round17Test` (extracted into one file) 8/8, with all Discover tests 75/75. Full `CoreLogicTest` / `Round17Test` not run here (they need more of the app), CI.
- Compose files (`DiscoverScreen.kt`, `Sidebar.kt`, `MainActivity.kt`, `SettingsHub.kt`) not compiled here: CI.
- `behaviour-check.sh` 914 markers, 0 missing; `english-check.sh origin/claude/t-275-discover`: TEXT/COMMENT/UI/MSG 0, CODE 6 = German dictionary keys (allowed); `protected-check.sh`: no change; `ui-check.sh`: 0 over baseline; pre-release-check section 2: PASS (5/5 new texts in every language).
- CI `build.yml` run 50004158283 on b171ec9e (all unit tests incl. full `CoreLogicTest` / `Round17Test`, debug build): green.

## Open points

- Device test B-364 (steps in the register).
- Native-speaker review of the 5 new translations.
- D3 reading and the place in the menu (see above).
- T-275f: picker and results in place of the ready state; `DiscoverPool.release()` when the screen closes.
