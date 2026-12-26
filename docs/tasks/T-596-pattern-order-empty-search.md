# T-596: empty search reads "No Treffer for ..." (audit W-01)

- **Goal:** a specific text pattern is not swallowed by a more general one.
- **Cause:** patterns are tried longest regular expression first. The general "No {0} for “{1}”" expression is slightly longer than the one
  for the empty search, so it won and left the German word for "results" in the sentence (every language except German).
- **Change:** `I18nCore.kt`: after that sort, a pattern that is a special case of an earlier, more general one moves in front of it. All other
  patterns keep their order. No text and no key changed.
- **Not chosen:** sorting by the length of the fixed text (proposed in the audit). It also changed composed texts, for example
  "Resume · 7 channels".
- **Affected files:** `I18nCore.kt`, `app/src/test/java/com/ipvio/stream/PatternOrderTest.kt` (new).
- **Acceptance:** the empty search shows "No results for ..."; no other pattern pair changes its winner.
- **Risks:** low. A simulation over all pattern keys (31,410 sample strings) finds three pairs with a new winner: the empty search and the two
  retry counters "({#0}/3)" and "({#0}/2)", whose English text is the same as before. The extra pass compares every pattern pair once per
  dictionary load; not measured on a device.
- **Documentation:** texts for the shared files below.
- **Test results:** the new test failed before the change (empty search only). After it: `testDebugUnitTest` 4,356 tests, 0 failed,
  2 skipped; `assembleDebug` ok; behaviour, protected, ui, focus and untranslated checks clean. Not device tested.
- **Status:** done, merged into `audit/night-2026-12-24`.

## Texts for the shared files

### CHANGELOG.md

- Fixed: an empty search no longer shows a German word in the other languages (for example "No Treffer for ..." in English).

### docs/BEHAVIOUR-REGISTER.md

### B-876 A specific text is not replaced by a general pattern

- Behaviour: when a search finds nothing, the whole sentence is shown in the app language.
- Code markers: `specialCasesFirst` in `I18nCore.kt`.
- Test steps (**not device tested**): 1. Set the app language to English. 2. Search for a word that finds nothing: "No results for ...".
  3. Choose the category "Movies" for a word that only finds channels: "No Movies for ...".

### docs/TESTING.md

| T476 | Order of text patterns (T-596): `PatternOrderTest` (empty search in English and Dutch, other categories, retry counters, partly overlapping patterns) | automatic |

### docs/WEBSITE.md

No page affected.

### docs/tasks/WORK_STATE.md

- T-596 (audit W-01, "No Treffer" in the empty search): done on `audit/night-2026-12-24-s20`, to be merged into the audit branch. Not device tested.
