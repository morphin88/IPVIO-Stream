# T-395 – Redesign: clean-up and code review of the whole branch

## Goal
Package 9a of the redesign. One look without a switch, no code left over from the old one, and a review of everything that differs from `dev`. Package 9b then looks at all pages together and writes the test list for the maintainer.

## Done
1. `origin/dev` (d783488) is an ancestor of `redesign`: nothing to merge.
2. The switch is gone: `LocalKeyLook`, `KeyLookScope`, `KeyLookPages`, the parameter `keyLook` of `AppDialog`, every branch behind them, the three button rows of the detail page. Checked first what was drawn outside a scope: no page or window, so nothing changes on screen. 99 pictures (TV, phone, detail, Sports Hub, search, windows, player, studio) before and after differ only in clock and programme times.
3. Left-over code removed: the old channel row, quick tile pictures and gradients with the background lookup that loaded them, `buttonColors`, `ErrorState`, `ProgressRing`, `StepRow`, unused tokens, the language choice of the import (`languageRows`, `preselectLanguages`, `excludedFor`, `toggleLanguage`), `menuHintKey`, `layoutHintKey` with their two dictionary rows, `LIVE_CONTROL_DP`, `QuickPanelLogic.settingsPage`.
4. Studio: "Undo" has its own symbol (an arrow that turns back), "Reset" keeps the circle.
5. `focus-check` finding in `SettingsTabs.kt` (`onEnter`): the rule had no effect since 27d5d8b, which took out the focus group because the tabs could not be reached on a real Fire TV. Not restored: that needs a device. The dead rule is removed, B-180 says what happens now (Up lands on the nearest tab).
6. Code review (skill `code-review`, high) against `origin/dev`: seven findings, all confirmed in the code and fixed, see below.
7. `protected-check`: no change. `untranslated-check`: no finding. `english-check`: two comments, one agent file and seven register markers translated or shortened; what it still lists are translation keys in code and tests, and `docs/redesign`.
8. The three register markers missing since before the redesign: the behaviour is there, the functions only got more parameters (T-379b, T-379e). Markers adapted, `behaviour-check` has 0 missing.

## Review findings (all fixed)
| Finding | Fix | Test |
|---|---|---|
| The large QR code opened again over the result page or the error after a login sent from the phone | it closes when the login arrives and when a load starts | device |
| Boomer Mode: "Continue watching" of a series showed only an error after an app start | episodes are loaded first, otherwise the series page opens | device |
| Boomer Mode: crash when one of the first channels is listed twice in the playlist | one tile per channel id | `BoomerLogicTest` |
| Sports Hub: "Schedule" kept the archive filter of "Watch in the archive" and hid all coming games | `HubCtx.schedule()` sets day and filter | device |
| Setup: "Change selection" did nothing for a Stalker portal or a saved playlist | choice and types are reset for both | `ImportFlowLogicTest` |
| Setup: "Try again" after an app start loaded the content types that were switched off | the form starts with the stored types | device |
| Boomer Mode: the page of an old movie appeared after leaving the mode | no movie page is kept while the mode is on | `BoomerLogicTest` |

## Not done, on purpose
- 132 dictionary keys have no literal use in the code any more since the redesign (425 were unused before it). A key can be put together at run time, so they stay; removing them saves little.
- `UpdateCard.kt` with `UpdateCardLogic.kt` is not shown since T-140, long before the redesign. `docs/FEATURES.md` says the code is kept, so it stays.

## Checks
- `testDebugUnitTest`: 3250 tests, 0 failures, 2 skipped (3258 before; tests of removed code are gone, 3 are new). `assembleDebug` passes.
- `behaviour-check` 0 missing, `ui-check` nothing new, `focus-check` 0 findings.
- Not run: any device. Test steps are in B-180, B-622, B-447, B-454 and B-455.

## Risks
- The fixes of the setup and of Boomer Mode depend on focus and loading times that only a device shows.

## Status
Done in code, not device tested.
