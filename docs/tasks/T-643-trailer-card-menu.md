# T-643 "Trailer" in the Home card menu

## Goal
Part 2 of the trailer change (maintainer decision, December 2026): a long OK on a Home title opens the card menu; its last entry "Trailer" plays that title's trailer in the big preview, also with the home switch off. The detail page is unchanged.

## Changes
| File | Reason |
|---|---|
| `HomeQuickMenu.kt` | The entry, last in the menu, only with a TMDB key and not for live channels. Label "Trailer" reuses the existing translated key |
| `Billboard.kt` | `askedId` and `ask(item)`; the asked title keeps its trailer until the focus moves; asked trailers start at once |
| `BillboardBackdropBaked.kt` | Same `asked` and delay for the baked backdrop |
| `BillboardLogic.kt` | Pure rules `trailerSetting`, `trailerDelayMs` |
| `HomeScreen.kt` | The trailer setting includes the asked title |
| `TrailerWarm.kt` | The engine is prepared whenever a TMDB key is there, because the menu can ask at any time (memory: see risks) |
| `TrailerAskLogicTest.kt` (new) | The rules |
| `BEHAVIOUR-REGISTER.md` (B-968), `TESTING.md` (T518), `CHANGELOG.md`, `WEBSITE.md`, `WORK_STATE.md` | Documentation |

## Risks
- The warm-up now runs on every device with a TMDB key that is not a weak one (about 68 MB on the Shield, as in T-634). Before, it ran only with a trailer switch on.
- The "Trailer" button on the detail page is not changed; it does not depend on the auto switch.
- Compose code (the menu, the focus on the big picture) is not covered by JVM tests.

## Status
In code on branch `claude/trailer-long-ok-menu`. Not built here (no Gradle). `ui-check`, `focus-check`, `untranslated-check`, `behaviour-check`: no finding. Not device tested.
