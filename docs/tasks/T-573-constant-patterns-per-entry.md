# T-573 Loading a list: no regular expression with a constant result per entry

Findings S5-05 (`docs/audit/stage-5-parser-database.md`) and S4-20 (`docs/audit/stage-4-sources.md`). Register entry B-853, TESTING row T453.

## Goal
Loading an Xtream list no longer runs regular expressions whose result is the same for every entry or that cannot match. Every generated
line, address and year stays byte for byte the same.

## Cause (from the code)
- `XtreamLogic.pathPart` checked the user name and the password again for every channel, movie, series and episode address. With special
  characters both were also encoded again each time.
- The file extension of every movie and episode went through a regular expression.
- The year patterns ran for names without a bracket and for empty dates. The parser ran its year pattern twice for a movie without a year
  (short name and full title, mostly the same text) and built the full title twice.

## Change
- `XtreamLogic.Acct.loginPath()`: "/user/password/" is made at the first address of a login and kept in the object. It does not count for
  equality, and a copy with another login makes its own.
- The file extension (1 to 5 ASCII letters or digits) is checked with a loop.
- The year pattern of a name runs only when it has `(` or `[`, the one of the date only when it starts with "19" or "20". The regular
  expression still decides, so digits outside ASCII behave on Android as before.
- `Models.kt`, only the year of a movie: same bracket check, the title is built once, and it is not searched when it equals the name.

## S4-20: does not hold in the app, nothing changed
The finding says that an address without a file extension puts a piece of its host or path into the diagnostics line. `episodeNote` has one
caller, `XtreamApi.episodeList`. All its addresses come from `episodeParts`, so from `episodeUrl`, which always ends in the checked
extension of the provider (1 to 5 letters or digits) or in "mp4". A new test holds this for every odd login and ending.

Pull request #375 was compared; no text and no code of it was used. It shows only 14 known extensions and "?" for all others. That would
change the line and hide real file types that are not in its list (for example rmvb, divx, vob, 3gp), which is what the line is there for.
What remains without it: a provider can put any 1 to 5 letters or digits into its extension field, and they appear in the line.

## Affected files
`XtreamLogic.kt`, `Models.kt` (year of a movie), test `XtreamLinesSameTest.kt` (new).

## Acceptance criteria
Steps of B-853 pass.

## Risks
Low. The same address must come out, because the id of a movie or channel is made from it (favourites, history). The test compares with a copy
of the old code.

## Test results
- `XtreamLinesSameTest` (6 tests): passed. With deliberate mistakes put into the code for a moment (shorter extension, no years from 2000 on,
  full title not searched) four of the six fail.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,043 tests (6 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,904 markers, 0 missing; the two new ones come with the register entry), protected-check, ui-check, focus-check,
  untranslated-check, english-check clean.
- Time to build the lines in a JVM test, not on a device, last three of twelve rounds, 60,000 entries each: channels 37 to 43 ms before,
  19 to 21 ms after; movies 56 to 60 ms before, 33 to 40 ms after; with special characters in the login channels 53 to 95 ms before, 22 to
  41 ms after. The parser change was not timed.
- Not run: device. Android has another engine for regular expressions; the bracket and "19"/"20" checks are necessary conditions of the
  patterns themselves, so they do not depend on the engine. No pictures: no file with composables changed.

## Open, not part of this task
`IdAliasLogic.stable` calls `pathPart` up to four times per movie and channel of a playlist whose login was changed. It could use
`loginPath()`. The file was not on the list of this task.

## Texts for the shared files

### CHANGELOG.md
- Loading an Xtream list does less work per entry: user name and password are prepared once per login instead of for every address, and the patterns for the year run only where they can match. All lines and addresses stay the same; not measured on a device (T-573, B-853).

### docs/BEHAVIOUR-REGISTER.md
### B-853 Xtream addresses and years stay the same with less work per entry (T-573)

- Expected: every channel, movie, series and episode of an Xtream playlist has the same address, name, year and id as before, also with special characters, spaces, slashes, percent signs or letters of other alphabets in the user name or password. Favourites, history and resume points stay. The diagnostics line "Series episodes: …" names only the checked file extension, never a piece of an address.
- Marker: `internal fun loginPath(): String = path ?:` in `app/src/main/java/com/ipvio/stream/XtreamLogic.kt`
- Marker: `private fun yearIn(s: String): MatchResult? =` in `app/src/main/java/com/ipvio/stream/Models.kt`
- Test steps (**not device tested**): 1. Update the app with an Xtream playlist that has favourites and history, refresh the playlist: both are still there. 2. A channel, a movie and an episode play. 3. Movies show the same year as before, also those whose name has no year. 4. If available, the same with a login that has special characters. 5. Change the password of a playlist to another valid login: playback uses the new one, favourites stay. 6. Open a series: Settings > Diagnostics > Log shows "Series episodes: N in M season(s), file type mkv".

### docs/TESTING.md
| T453 | Lines and addresses of the Xtream API and movie years (T-573): `XtreamLinesSameTest` compares with a copy of the old code: 120,000 rows with about 200 logins (special characters, spaces, slashes, percent signs, line breaks, other alphabets, emoji), every character as file extension, about 60,000 lines through the parser with odd brackets, digits, commas and quotes; the login part is made once per login and not kept for a changed one; the file type in the episode line is only the checked extension | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-573 (B-853, TESTING T453): user name and password are prepared once per login, patterns for the year run only where they can match. S4-20 does not hold in the app and pull request #375 is not needed for it (decision of the maintainer whether to close it). Open: every device step of B-853, the effect is not measured on a device; `IdAliasLogic.stable` could use the same kept part.

## Status
Done in code, not device tested.
