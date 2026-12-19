# T-275d: Settings > Discover (switches, reset, clear) and dictionary rows

- **Status:** implemented on branch `claude/t-275-discover` (own commit, no pull request, on request). **Not device tested.**
- **Parent:** T-275 IPVIO Discover. Plan: `docs/tasks/T-275-ipvio-discover-PLAN.md` on `claude/upbeat-darwin-bldxit`, sections 4, 6, 7, 11. Previous steps: `T-275ab-discover-logic-and-store.md`, `T-275c-discover-pool.md`.
- **Depends on:** T-275b (`DiscoverStore`, `DiscoverPrefsLogic`), T-275c (`DiscoverPool.off`). Used by T-275e (menu entry reads `menuOff`, `SettingsNav.DISCOVER`), T-275f (explanation texts via `DiscoverSettingsLogic.reasonText`, the switches), T-275g (setup step writes `on`).

## Goal

Place (2) of plan section 6: a Settings page "Discover" with the switches of `DiscoverStore` for the active profile, "Reset recommendation profile" and "Clear recommendation history" (danger style with confirmation, DESIGN 4.1), switching the main switch off calls `DiscoverPool.off()`. Dictionary rows for every new text in all 15 languages, including the explanations of `DiscoverLogic.Reason`. No menu entry and no Discover screen (T-275e/f).

## Decisions

- **"Group" = a settings page (tile), not a sixth column** (confirmed by the maintainer, 17 Dec 2026: the tile stays in "Account"). The settings overview is one screen grid of at most 5 groups with at most 4 tiles each (T-161, `SettingsGroupsTest`). All 5 groups exist; only "Account" (`Konto`) had room. Discover is page 22 there (after Profiles, API keys, Parental controls): per profile and needs the TMDB key, both on that group's pages. Moving the tile into another group later changes no page (index = page).
- **Main switch without a stored choice** (D3, reading still to be confirmed): shown and treated as on when a TMDB key works (`DiscoverSettingsLogic.effectiveOn` = `effectiveOn(stored, keyWorks, existingUser = true)`). New users get a stored choice from the setup step (T-275g); until T-275g exists, a new user with a working key also sees it on. One place to change if D3 is read otherwise.

## Files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/DiscoverSettingsLogic.kt` | new, no Android imports: page index 22, the rows (stored key, German text, description, inverted for `menuOff`), shown and stored value, `stopsPool` (on → off), effective main switch, texts of the data actions and the no-key hint, `reasonText` / `reasonTextOf` (`discover.reason.*` → German dictionary key), `allTexts` |
| `app/src/main/java/com/ipvio/stream/DiscoverSettingsPage.kt` | new Composable: `ToggleRow` × 8, `Hint` (no key), `SectionTitle` + `PillRow` with two `ConfirmPill` (danger), `AppToast`. Reads `ipvio_discover` once when the page opens (and after each change), like the other settings pages; nothing else runs |
| `app/src/main/java/com/ipvio/stream/SettingsHub.kt` | tile 22 "Discover" (icon `Sparkle`, the title is a name and is not translated), group "Konto" gets 22, `when` branch, `SettingsNav.DISCOVER`, settings search hit "Discover" |
| `app/src/main/java/com/ipvio/stream/DictT275.kt` | new: 30 rows (main block de…it, own columns nl, ar, pl, zh, pt, he, uk). "Automatisch aktualisieren" reuses its older row |
| `app/src/main/java/com/ipvio/stream/Lang.kt` | registers `DictT275` and its seven columns |
| `app/src/test/java/com/ipvio/stream/DiscoverSettingsLogicTest.kt` | new, 9 tests |
| `app/src/test/java/com/ipvio/stream/SettingsGroupsTest.kt` | pages 0..22, Discover in the grid |
| `docs/TESTING.md` (T183), `docs/BEHAVIOUR-REGISTER.md` (B-363), `CHANGELOG.md`, `docs/tasks/WORK_STATE.md` | docs |

## Stored data

Nothing new and nothing renamed: the page writes the existing keys of `ipvio_discover` (T-275b) through `DiscoverStore.setFlag`, `resetProfile`, `clearHistory`. `Backup.NAMES` unchanged (T-275h, D5). The page has no "Reset this page" button (`SettingsResetLogic.RESETTABLE` is 0..8); "Reset all" does not touch `ipvio_discover` (unchanged behaviour, a decision for T-275h if wanted).

## English labels (for docs and release notes)

Tile "Discover" / "Suggestions by mood and time"; "Use Discover"; "Show the menu entry when Discover is off"; "Mood choice (MoodPicker)"; "Personal suggestions"; "Learn from my reactions"; "Show explanations"; "Update automatically"; "Use history and progress"; section "Data in this profile"; "Reset recommendation profile"; "Clear recommendation history"; hint "Discover needs a TMDB key (Settings > API keys)."; explanations "Because you liked similar titles", "Matches your taste", "Fits your mood", "Fits your time", "Highly rated", "A surprise for you".

## Acceptance criteria

1. All switches of plan section 6 on one page, stored per profile. Met in code (rows tested against the stored keys); not run on a device.
2. Main switch off → `DiscoverPool.off()`, data kept. Met in code (`stopsPool` tested; `DiscoverStore.setFlag` does not touch the profile data).
3. Reset and clear in danger style with confirmation, keep every switch. Met (shared `ConfirmPill`, red outline, second OK; store functions from T-275b).
4. Every new text in all 15 languages; explanation keys map to dictionary rows. Met (test and pre-release translation check).
5. Light: no work at app start, nothing on the UI thread except reading the small preferences file. Met (no call outside the page; `MetaRepo.enabled()` is a field check).
6. No new look: only `ToggleRow`, `ConfirmPill`, `PillRow`, `Hint`, `SectionTitle`, `SettingsCard` (DESIGN 4.1, ui-system). ui-check 0 over baseline.

## Test results

- `DiscoverSettingsLogicTest` 9/9; with `DiscoverLogicTest` 19/19, `DiscoverPrefsLogicTest` 12/12, `DiscoverPoolLogicTest` 15/15: 55/55 (kotlinc 2.0.21, JUnit 4.13.2). Gradle not run. The first run found a German hint in the code that differed from its dictionary key; fixed.
- `DiscoverSettingsPage.kt` type-checked with kotlinc against small stubs of Compose runtime and the app functions it calls: no error. `SettingsHub.kt`, `Lang.kt` and `SettingsGroupsTest` not compiled here (Compose/Android): CI.
- `behaviour-check.sh` 905 markers, 0 missing (before the new entry); `english-check.sh origin/claude/t-275-discover`: TEXT/COMMENT/UI/MSG 0, CODE 14 = the German dictionary keys in `DiscoverSettingsLogic.kt`, KEY 1 (allowed); `protected-check.sh origin/claude/t-275-discover`: no change; `ui-check.sh`: 0 over baseline; pre-release-check section 2 against `origin/claude/t-275-discover`: PASS, all 30 new texts translated in every language, file registered.
- CI `build.yml` run 50002044524 on f1f4ab98 (unit tests incl. `SettingsGroupsTest`, debug build): green.

## Open points

- Device test of B-363 (steps in the register).
- Native-speaker review of the 30 new translations.
- `autoUpdate` is stored but not wired yet (T-275c open point; T-275f if needed). `useHistory`, `personal`, `explain`, `picker` take effect with the screen (T-275f); `menuOff` with the menu entry (T-275e).
- D3 reading (see above).
