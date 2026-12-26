# T-633 One "Language" button on movie and series pages

Decided by the maintainer on 25 December 2026 for release 1.6, after a test build on the TV. Replaces the row of Play buttons per language of
T-530. The number T-633 is also that of `T-633-small-usability-points.md`.

## Goal
One Play button ("Play · German") and beside it one "Language" button with a list of all languages, the current one marked. Both in the normal
button row. The playback options lose the language choice.

## Affected files
`DetailScreen.kt`, `PlayLangLogic.kt`, `DetailOptionsLogic.kt`, `Dropdown.kt`, `DictT633.kt`, `Lang.kt`, `DictT530.kt` (removed: "More
languages" is no longer used), `tools/device-test/tv_e2e_scenarios.py`.

## What the old language choice could do, and where it is now
| Old | Now |
|---|---|
| "Automatic" (languages inside each episode) | "Automatic" on top of the list once a language or source is remembered. It now also clears a remembered source, because a press on an untagged language is kept as a source |
| Choose for all episodes without playing, and replace the remembered audio track (T-346) | Long OK (touch: long press) on a language; a line below the list says so |
| Series listed once per language: open the other version without playing | The same long OK |
| Raw tags of the sources ("DE") | Language names; two tags of one language are one entry, the quality and source choices stay |

Picking with a short OK does what the old language button did (plays, remembered as before). Movies never had a language dropdown; their
source choice is unchanged.

## Acceptance criteria
B-812, B-953, B-958.

## Risks
- Long OK is a hidden action apart from the line below the list.
- A short OK does not replace an audio track remembered in the player after an app restart (as with the T-530 buttons).
- The two new texts are not checked by native speakers.

## Documentation
CHANGELOG, B-401, B-812, B-815, B-953, B-958, TESTING T417 and T508, WEBSITE.md, DESIGN.md.

## Test results (25 December 2026)
- `testDebugUnitTest assembleDebug`: 4,737 tests, 0 failed, 3 skipped; debug build ok. Maven Central through a session-local mirror script.
- behaviour, ui, focus and untranslated checks: no finding.
- Not run: lint, emulator and device (also not the changed `tv_e2e.py` scenarios L1 to L4, only parsed).

## Status
Done in code on branch `claude/t633-one-language-button`. Not tested on a device or emulator.
