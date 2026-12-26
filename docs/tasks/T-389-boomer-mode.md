# T-389 - Redesign: Boomer Mode

## Goal
Package 5 of the redesign: rework the simple mode as approved in `docs/redesign/FUNCTIONAL_PROPOSALS.md` section 3, for older or untrained people with a remote, three metres from the TV. Bring its settings page to the studio. Contains the merge of T-384 (B-441).

## Critique before the change (impeccable critique, native, by one reviewer from code; 17 of 40)
| Heuristic | Score | Main finding |
|---|---|---|
| Status | 2 | loading text, but a failed playlist looked like "nothing set up" |
| Real world | 3 | plain title, "Boomer Mode" devalues the audience |
| Control | 0 | the only exit was hidden (10 seconds Back); after a movie the full detail page appeared |
| Consistency | 1 | series page, player bar and dialogs of the normal app inside the simple mode |
| Error prevention | 2 | Back was safe, but the volume keys were swallowed during a channel |
| Recognition | 1 | the way out had to be remembered |
| Flexibility | 2 | many options, 8 rows and 7 look settings |
| Minimal | 2 | up to 8 rows |
| Errors | 2 | a movie that fails for some reasons left a black screen |
| Help | 2 | long hints in the settings, none in the player |

## Affected files
- New: `BoomerLogic.kt`, `BoomerExit.kt`, `BoomerSettings.kt`, `DictT389.kt`; tests `BoomerLogicTest`, `DictT389Test`.
- Rewritten: `Boomer.kt`, `BoomerExitLogic.kt`.
- `MainActivity.kt` (series page, quiet mode, preview), `PlayerScreen.kt` (Boomer branches only), `SettingsHub.kt`, `ViewLive.kt`, `Studio*.kt`, `AppearanceStudio.kt`, `HomeLayout.kt` (old editor removed), `RestTouchLogic.kt`.

## Decisions (maintainer away, recommended solution taken)
- German name new, English name stays "Boomer Mode" as in the order for this package.
- The order of the areas can still be changed: a stored order keeps its meaning.
- "TV" cannot be hidden. If an older version hid it, it stays hidden until it is switched on.
- Opening the settings page still needs the PIN when leaving is protected; otherwise the protection could be switched off there.
- "Reset" keeps chosen channels and titles, like favorites elsewhere.
- Touch player: four buttons (back, previous, pause, next); in a movie the two in the middle jump.

## Audit after the change (impeccable audit, native; from code and pictures, no device)
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | light text on every surface, icon and text, 48 dp on touch, follows the system font size; the hold button has a click action for screen readers. TalkBack not tried |
| Performance | 4/4 | no motion, no shadow, no gradients, lists are lazy, the question replaces the page. Not measured on a device |
| Theming | 4/4 | tokens only |
| Conformance | 3/4 | Back does not leave the app, on purpose |
| Adaptivity | 3/4 | TV, phone landscape and upright drawn; tablet not |

Fixed in polish: the cursor stood on the exit button after loading; it was lost after the question was closed; the focused text was dimmed by the default indication; upright the first heading was scrolled away.

## Open
- The quiet entry at the first start of the app (proposal section 3) belongs to the first setup: package 7.
- The PIN pad is the shared one, drawn larger; its new look follows with the dialogs in package 7.
- Not drawn: holding the button to the end, playback, the message for a failed channel.
- `RestTouchLogic.layoutHintKey` is only used by tests now (clean-up in package 9).

## Status
Implemented on `redesign`. Not device tested. Device steps: B-622.

Checks run: `testDebugUnitTest` 3192 tests, 0 failures, 2 skipped; `assembleDebug`; behaviour-check 3 missing markers (all older); ui-check 0 over baseline (baseline lowered); protected-check clean; untranslated-check clean.
