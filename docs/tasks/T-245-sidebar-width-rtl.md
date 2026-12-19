# T-245 – Sidebar width in Arabic and Hebrew (issue #331)

Goal: with the app language set to Arabic, the open sidebar is no wider than its entries need, the same as in English.
Issue: emrodev/ipvio-stream #331 "Sidebar Still Too Wide in Arabic (RTL Layout)". Follow-up of T-209 (issue #283).
Branch `claude/issue-331-rtl-sidebar` from `dev`. No pull request.

## Analysis

- The open width is `SidebarWidthLogic.openWidthDp(longestLabelDp, k)`. `longestLabelDp` is measured in `Sidebar.kt` from
  `MENU_LABELS + "Handy-Suche"` (the German keys in `Store.kt`).
- The entries are drawn with `Text`, which shows `Lang.tr(text)`: the translated label. So the bar is sized for the German
  keys, while Arabic labels are shorter and the bar stays wide. T-209 noted this as an open risk ("translated labels ... are not measured yet").
- The measurement did not depend on the language. The `remember` key was `(textMeasurer, density, Design.k)`, so a language
  change alone would not re-measure.
- Right-to-left layout (`MainActivity.kt`) applies to `ar` and `he` only. Other languages are left to right.

## Decision

Maintainer (12 Dec 2026): measure the translated labels for right-to-left languages only (`ar`, `he`). Other languages keep the
German keys, so their width does not change (no visible change for existing English or other users).

## Affected files

| File | Change |
|---|---|
| `app/src/main/java/com/ipvio/stream/SidebarWidthLogic.kt` | new `isRtl(langCode)` and `labelsToMeasure(keys, langCode, translate)` (pure, no Android imports) |
| `app/src/main/java/com/ipvio/stream/Sidebar.kt` | measures the labels returned by `labelsToMeasure`, `Lang.tr` applied for RTL; the `remember` key includes the language code |
| `app/src/test/java/com/ipvio/stream/SidebarWidthLogicTest.kt` | 3 new tests: RTL codes, RTL measures translated labels, other languages keep the keys |
| `CHANGELOG.md` | line under Unreleased |
| `docs/BEHAVIOUR-REGISTER.md` | B-263 |
| `docs/TESTING.md` | T86 |
| `docs/tasks/WORK_STATE.md` | handoff update |

## Acceptance criteria

1. JVM test `SidebarWidthLogicTest` passes (7 tests).
2. behaviour-check: 0 missing markers (B-263 included).
3. ui-check: no new colour or radius (no UI tokens touched).
4. English and German: `Sidebar.kt` measures the same keys as before.
5. Device (maintainer): Arabic and Hebrew sidebar narrower, labels fully visible; English and German unchanged. Steps in B-263.

## Risks

- The Compose measurer (`rememberTextMeasurer`) uses the default font, while `Text` applies the app's chosen font
  (`General.fontFamily()`). The measured width may differ slightly from the drawn one. **Unverified** on device.
- Arabic labels can be wider than the German ones for some entries (for example "Handy-Suche"); then the bar grows
  for Arabic. That is the intended measure, but it must be checked on device.
- Only the width is changed. The content margin (`sidebarPad`, `SideStart`) follows `DS.SidebarW`, so content moves with it in "always with text" mode.
- `Sidebar.kt` could not be compiled here (it needs the Android SDK). Its change is one call plus a key.

## Test results

- JVM: `SidebarWidthLogicTest` 7/7, compiled with kotlinc 2.0.21 from the Gradle distribution and run with JUnit 4.13.2 (in session).
- behaviour-check: 705 markers, 0 missing (in session).
- ui-check: 0 entries over baseline (in session).
- english-check against origin/dev: 1 CODE finding, the existing key `"Handy-Suche"` (already in the code, now on a changed line; it is a translation key).
- protected-check against origin/dev: no change in protected identifiers.
- Not run: Gradle build, Compose compile of `Sidebar.kt`, device test.

## Status

Implemented, not compiled, not device tested. Waiting for the maintainer's device test (B-263).
