# T-356 – Stalker movies play in the wrong language (French/Hindi instead of English)

## Goal

On a Stalker portal that lists every language as its own title ("Michael 4K", "Michael 4K (French)",
"… (Hindi)"), a user whose audio language is English gets the French or Hindi version, and the player shows a
single track. StbEmu plays the English version of the same title on the same MAC. After this task the app plays
the version in the user's audio language whenever the portal has one, and says clearly when it has none.

## Analysis (2026-12-16, real portal, MAC of the maintainer's test account, read-only requests)

Evidence, not assumptions:

| Fact | Evidence |
|---|---|
| The portal has one title per language, each with exactly one file | `get_ordered_list` items: `has_files: 1`; names "… (Hindi)", "… (French)", "… (Tamil)" |
| Each file carries its language | file list of movie 951506: name "English / Ultra high quality (4K)", `languages` = `a:1:{i:0;s:2:"en";}` (PHP-serialized); movie 951632: "French / …", `fr` |
| The French file has one audio track | ffprobe: h264 3840x2074 + one AAC stereo track tagged `fre` (matches "Track 1" in the app) |
| There is no hidden English track to switch to | English exists only as the separate title "Michael 4K" (category "ENGLISH MOVIES \| 4K") |
| The app never loaded the English title | `StalkerApi.kt:210`: at load, only the first page (14 newest) of each movie/series category is read; the rest on opening the category. "Michael 4K (French)" is the 14th entry of page 1 of "FRENCH \| 4K" (329 titles); "Michael 4K" is not on page 1 of "ENGLISH MOVIES \| 4K" (1,150 titles). 125 categories x ~14 ≈ the 1,081 movies the app showed |
| The two titles would merge into one card | `Models.kt:380` `clean()` removes "4K" and anything in brackets: both become "Michael" (2026), same `mk`; `LangMergeLogic.merge` shows one version per title |
| Merge prefers the app language, not the audio language | `LangMergeLogic.pref(appLang)` = `listOf(appLang)`; `Store.audioLang` / `audioLang2` are not used. If no version is in the preferred language, the first in list order wins |
| Play never changes language by itself | `MainActivity.kt:456`: fallbacks stay in the language of the chosen version |
| The portal ignores `search=` | `get_ordered_list&search=Michael` returned the normal list; `sortby=name` paging works (used to find the titles) |

Root cause: partial loading (first page per category) leaves only the non-English version of many titles in
memory. The app then shows and plays the only version it has. The "always Hindi" reports have the same cause:
"HINDI DUB \| ENG MOVIES" gets new uploads often, so its first page holds Hindi dubs of English films whose
English originals are deeper in their categories.

Contributing causes:
1. The version choice ignores the audio language setting (`LangMergeLogic.pref`).
2. The card and the detail page do not say that the version shown is French/Hindi, so the user cannot tell before playing.
3. The player shows "Track 1" for a track the stream tags `fre` (**unverified** where the tag is lost: HLS master
   playlist without `LANGUAGE`, or the app's label code).

## Changes

Implemented 2026-12-16 (steps 1 to 5; step 6 is open):

1. `LangMergeLogic.kt`, `LangVersions.kt`: preferred languages = audio language, second audio language, then app
   language (`LangMergeLogic.pref(audio, audio2, app)`, `LangVersions.pref()`). The audio choice now decides the
   version. Reason: Settings audio "English" with German menus picked the German or French version.
2. `LangTagLogic.kt`: a language word in brackets at the end of a title, also before a year, is the title's language
   ("Michael 4K (French) (2026)" = French; `detectWordSuffix`). Changed from the plan: the file's `languages` field is
   not read, because it is only available per file request (one more request per title); the bracket word and the
   category name were enough on the evidence portal.
3. `StalkerFindLogic.kt` (new, pure), `StalkerApi.findTitle` / `namePage`, `StalkerFind.kt` (new): detail page of a
   movie or series whose shown version is not in a preferred language and has no known preferred version: look for
   the same title in the not-loaded pages of the categories of the preferred languages (`StalkerMore.pending`),
   name-sorted paging (`sortby=name`) with a binary search over the pages. At most 40 requests
   (`DETAIL_BUDGET`); a category is skipped when the rest of the budget cannot cover it; the search ends at the first
   category with a match; a portal whose pages are not in name order (checked on page 1 and the last page) costs 2
   requests per category. Found titles are added like titles loaded on demand (`PlaylistStore.appendItems`) and are
   kept as versions of the shown title (`LangVersions.addFound`, also in the database mode through
   `Sources.withFound`). Each title is looked up once per list; `PlaylistStore` resets it with a new list.
4. `SearchScreen.kt`: a search text of 3 or more characters is looked for the same way (prefix match), 1.5 s after
   the last key. All search look-ups share 60 requests per 2 minutes (`StalkerFindLogic.RequestBudget`); a newer text
   stops the older search at its next request; name-sorted pages are kept for the session (150 pages,
   `StalkerApi.namePages`), so typing "m-i-c-h-a-e-l" reads each page once. A text already searched to the end is not
   searched again, nor any longer text that starts with it.
5. `DetailScreen.kt`: Play starts the version in the first preferred language that exists (an explicit source choice
   still wins). When the version that will play is in a language the user does not prefer, the header shows its code
   (e.g. "FR") next to the quality badge. Versions are offered in the existing "Playback options > Source" list with
   the language first (T-099).
6. Open: player track labels from stream tags (`fre` shown as "Track 1"). Not investigated.

Test tools (not shipped in the app):

- `docs/testing/mock/portal_snapshot.py`: copies the shape of a real portal (names, counts, categories; no addresses,
  tokens or images) to `.state/portal_snapshot.json` (git-ignored, mode 600).
- `docs/testing/mock/replica.py` and the `replica` profile of `mock_iptv.py`: serves that snapshot like the portal
  (page 1 by date, generated older titles up to the real counts, `sortby=name`, `search=` ignored, file languages,
  test videos with English, French and Hindi audio tags).
- `docs/testing/mock/api_check.py --replica`: 7 API checks of the replica.
- `tools/device-test/eval-language-versions.sh`: T-357 set L on a device or emulator (L1, L5, L6, L9).

## Not changed

- SharedPreferences names and keys, backup JSON keys (`Backup.NAMES`): no new store; found versions are held in memory.
- UI strings that exist: new strings only, added to the dictionaries with all languages.
- Xtream and M3U loading.
- `PlayerScreen.kt` playback logic (step 6 touches only labels).

## Acceptance criteria

1. With audio language English and a portal shaped like the evidence above, the "Michael" card plays the English
   version after step 3 has found it; with audio language French it plays the French version.
2. With audio language English and app language German, a title that exists in English and German plays English.
3. A title that exists only in French shows "French" on the card and on the detail page before playing.
4. The detail page of "Michael" lists "English · 4K" and "French · 4K" as versions after the lookup.
5. The lookup sends at most 40 portal requests per detail page and none when the shown version is already in a
   preferred language; a portal that ignores `sortby=name` gets at most 3 requests.
6. `languages` values `a:1:{i:0;s:2:"en";}`, `a:2:{i:0;s:2:"en";i:1;s:2:"fr";}`, empty and malformed are parsed
   correctly (malformed = unknown, no crash).
7. The player menu shows "French" for a track tagged `fre`.
8. Search (reported by the maintainer 2026-12-16: searching "Michael" shows neither the English version nor both):
   for a Stalker list, search also finds titles that were not loaded at start, using the same name-sorted lookup
   as step 3 in the categories of the preferred languages, and shows every language version it finds with its
   language label. A search that finds no match on a portal that ignores `sortby=name` says that the result
   only covers loaded categories.
9. Existing behaviour-register entries for language merge (T-099), version labels and the language filter still pass.

## Risks

- Extra requests on single-device or rate-limited portals: capped (criterion 5), paused, stopped on 429 like the loader.
- Binary search relies on the portal's name order; a portal with a different collation can miss the title (then the
  card still says "French", criterion 3).
- Merging by cleaned title can join two different films with the same name and year; unchanged risk from T-099.
- Touches the IPTV core (CLAUDE.md section 5) and visible behaviour (section 6).

## Documentation

`docs/IPTV.md` (Stalker loading and language versions), `docs/BEHAVIOUR-REGISTER.md` (new entry: version in audio
language; lookup cap), `docs/TESTING.md`, `CHANGELOG.md`. Evaluation scenarios in T-357.

## Test results

Run 2026-12-16 on this machine (Android Studio JBR, `./gradlew --no-configuration-cache`):

- `testDebugUnitTest`, whole suite: 1813 tests, 0 failures, 0 errors, 2 skipped (266 classes). New or changed:
  `StalkerFindLogicTest` 18/18, `LangMergeLogicTest` 22/22, `LangTagLogicTest` 7/7.
- `assembleDebug`: passed.
- `.claude/scripts/behaviour-check.sh`: 759 markers, 0 missing (including the new B-407).
- `api_check.py --replica` against the replica mock: 35/35 passed.
- Emulator (Android TV, `emulator-5556`), replica of the maintainer's portal, `tools/device-test/eval-language-versions.sh`:

  | Check | Release 1.5.7 | This branch (debug build) |
  |---|---|---|
  | L9 search "michael" shows Michael | pass (the French card only) | pass |
  | L5 Source list has English and French | fail (French only) | pass ("Français · 4K", "English · 4K") |
  | L1 Play serves the English file | **fail (French file served)** | **pass (English file served)** |
  | L6 look-up requests | none | search 50 of 60, detail 0 of 40 |

  First runs of this branch found two problems that are fixed above: each typed prefix started its own search with its
  own budget (138 requests for one word), and the detail page read four more categories after it had found the title.
- Detail-page look-up without a search before it: ran in an earlier emulator run (27 requests, English served) before
  the "stop at the first match" change; not run again after it.
- Not run: Shield or Fire TV device test (Shield 1 adb unauthorized, Shield 2 not reachable), real portal with the
  fixed build, database mode with a large list, criterion 6 (languages field, not implemented), criterion 7 (step 6).

## Status

Approval: the maintainer asked to "fix entire thing and test entire thing" (2026-12-16).

Implemented, steps 1 to 5. Step 6 (track labels) and the search note for portals that ignore `sortby=name`
(second half of criterion 8) are open. Not device tested on real hardware.

