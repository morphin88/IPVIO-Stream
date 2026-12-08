# T-126 Design stage C, package 5: Default background for new installs

Status: implemented (3 Dec 2026), not built, not device tested.
Branch: `ui/stage-c-4-background-tab` (from `ui/redesign`). Depends on T-112. Approved by the maintainer ("go" after the open list that named the default background).

## Goal
DESIGN.md 2.1: the default background for new installs is deep blue `#070B14` (the preset "Tiefblau", index 4 in `Look.BGS`) instead of IPVIO Navy `#0B0F19`. Existing users keep the background they have (the stored choice is user data, CLAUDE.md section 5).

## Affected files
| File | Change |
|---|---|
| `LookDefaultsLogic.kt` (new) | `isFreshInstall(hasAccent, hasBg, hasVersion)` and `startBg(fresh)`, no Android imports |
| `Look.kt` | `DEFAULT_BG` = index of "Tiefblau"; new `LEGACY_BG` = 0 (the old default) |
| `Store.kt` | The fresh-install check runs before the one-time look migrations write anything; only a fresh install gets the new background from them. The fallback for a missing stored value stays the old one (`LEGACY_BG`) |
| `app/src/test/.../LookDefaultsLogicTest.kt` (new) | JVM test |

No SharedPreferences name or key was renamed or added; `look_bg` keeps its meaning (index into `Look.BGS`, list not changed).

## Not in this package
- **Active tab with a dot:** the header tabs only exist on the Home screen and each one opens another screen, so no tab is ever "active" there. A dot needs a new notion of an active tab (new behaviour); not invented.
- **Logo and app icons:** protected logo files (DESIGN.md section 5 says an own approved task); the new SVGs are in `docs/brand/`.

## Interpretations (tell the maintainer)
- "Settings > reset" now resets the background to Tiefblau (the new default), not to Navy.
- An old install that never stored a look setting at all (very old version) keeps Navy.
- Preset names and the order of `Look.BGS` are unchanged; "IPVIO Navy" stays selectable.

## Risks
- Only fresh installs see a change. No type check here; CI and Android Studio will show a compile error.

## Device test steps
1. Update an existing install: the background stays exactly as before (check Settings > View > background shows the same choice).
2. Clear the app data (or install fresh): the first start shows the deep blue background; Settings > View lists "Tiefblau" as chosen.
3. Choose another background, restart: it stays.
4. Settings > reset all: the background goes to Tiefblau.

## Test results
- JVM: `LookDefaultsLogicTest` run here with kotlinc 2.0.21 and JUnit 4: 2/2 passed.
- Syntax check of `Look.kt`, `Store.kt`: 15 messages before and after, no new error.
- `.claude/scripts/ui-check.sh`: exit 0.
- Not built, not device tested.
