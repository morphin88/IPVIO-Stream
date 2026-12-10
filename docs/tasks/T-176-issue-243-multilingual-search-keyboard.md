# T-176: More keyboard languages in the search keyboard (issue #243)

**Status:** option C (Arabic first) approved by the maintainer and implemented (not compiled, not device tested). Earlier: analysed, plan only. A new keyboard layout is visible to existing users and adds UI texts (CLAUDE.md section 6). Waiting for approval and the layout decision below.
**Issue:** #243, "Multilingual Keyboard Support for TV Box Search". The reporter's screenshot suggests Arabic (the issue itself does not say which languages; the screenshot was not read here).
**Behaviour entries:** none yet; one new entry with the decision.

## Checked on origin/dev

- The app's own search keyboard is `SearchKeyboard` in `SearchScreen.kt`: QWERTY in every language (maintainer decision, 23 Nov 2026), a number row, a symbols layer and one "special letters" layer (`KB_SPECIAL`: Latin letters with accents). There is no layer for Arabic, Hebrew, Cyrillic or Greek letters. B-101 already notes: "The on-screen keyboard has no Hebrew letters yet".
- Workaround that exists today: "Device keyboard in search" in Settings (English label, `DictK.kt`) and tapping the query box open the device keyboard with all its languages, voice input and paste.
- The keyboards of the TV guide and channel searches are separate (CHANGELOG, search layout entry).

## Goal

Users of non-Latin languages can type with the app keyboard, or are pointed to the device keyboard.

## Options

**A: letter layers per script, chosen from the app language.** Add layers for Arabic, Hebrew, Cyrillic (and Greek); a key on the keyboard switches layers, the first layer follows the app language. Layout data goes into a pure `*Logic.kt` (layers by language code), JVM test for "language code gives layer" and "every layer has the same row count". Pro: works for all TV boxes. Con: new key labels, right-to-left rows, search normalisation must fold the letters (`SearchIndex.norm`, unverified for Arabic diacritics), 15-language review of one new label.
**B: keep one layer, add a hint.** When the app language is non-Latin, show a hint under the keyboard or open the device keyboard by default (no new layouts). Small, but depends on the box having a working IME.
**C: A only for Arabic first** (the reported case), others later.

**Recommendation:** C, then extend. Needs: which languages the reporter needs (ask), approval for the visible change.

## Affected files (for A or C)

- `SearchScreen.kt` (`SearchKeyboard`, `KB_*`), a new `SearchKeyboardLogic.kt` (layers), a test in `app/src/test/java/com/ipvio/stream/`, `DictT176.kt` + `Lang.kt` registration for the layer-switch label, `docs/BEHAVIOUR-REGISTER.md`, `CHANGELOG.md`.
- Not touched: stored search history, search index files, the TV guide and channel keyboards (separate task if wanted).

## Risks

- Right-to-left rows on the grid: focus order for the D-pad (Left/Right) must follow the visual order (compare B-101, Arabic layout).
- Search matching of Arabic and Hebrew titles has to be checked in `SearchIndex.norm` before the layer is useful.

## Open questions

1. Which language(s) does the reporter need? (Comment on the issue is the maintainer's call; I did not comment.)
2. Option A/C or B?
3. Should the TV guide and channel search keyboards get the same layers?

## Test steps for the maintainer (after implementation)

1. Language Arabic: Search > keyboard shows an Arabic layer; typing a letter finds titles with it.
2. Switch layers with the key and back; the number row and Clear all still work.
3. D-pad Left/Right follows the visual order in a right-to-left layer.

## Test results

Code read only. No build, no JVM test, no device test.

## Implementation (option C)

- `KeyboardLayersLogic.kt` (new, no Android imports): layers per language (`ar`: Arabic, Latin, special; others: Latin, special), next layer, key label, `ARABIC_ROWS` (3 x 11). `KeyboardLayersLogicTest.kt`: 5 tests, not run.
- `SearchScreen.kt`: `SearchKeyboard` and `SketchKeyboard` use a layer state instead of the `special` flag; the layer key shows the next layer's name. For languages other than Arabic the behaviour is the same as before.
- No new UI text: the key labels are "ع", "abc", "äöü" (letter names). So no `DictT176` and no translation work.
- Checked in the code: `SearchIndex.norm` (NFD, marks removed) folds أ إ آ to ا and ؤ ئ to و ي, so those are not needed on the keyboard; ة, ى, ء stay separate letters. Search matching of Arabic titles itself is unverified on a device.
- Open: the TV guide and channel searches share `SearchKeyboard` and get the layer too (open question 3 answered by the shared code). Other scripts (Hebrew, Cyrillic, Greek) are not added. Rows of 11 keys are narrower than the digit row (unverified how it looks on a TV).
