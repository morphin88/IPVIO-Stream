# T-392 – Redesign: first setup and playlist import

## Goal
Package 7b of the redesign. Someone who opens the app for the first time knows what to do without help, gets there with the remote without much typing, and is told the cause and the next step when something fails. Approved scope: `docs/redesign/FUNCTIONAL_PROPOSALS.md` section 4, and from section 3 the quiet way into the simple mode.

## Critique before the change (impeccable critique, from code: 18 of 40)
- Step 1: heading and main button said the same, what a user needs stood last as a long grey notice; the phone was a second, equal offer next to the main button (P1).
- Three kinds of login without a word on which one fits (P1).
- An error was one red line below the form, off the screen on TV; the cursor went back to the first mode; no next step (P1).
- The content switches and the user agent were lost after a failed load, because their state stood below the loading screen; a type switched on again after a failed try stayed off (P1, found while reading).
- After a load the page simply disappeared, without a word on what came in (P2).
- Content choice: "Load", "Next" and "Load everything" next to each other without a difference in words; categories without a language were invisible in the first step; 11 sp text (P1).
- Four copies of a tile and two phone cards; white focus next to the new pages (P2).
- Phone in landscape: nothing kept the edited field above the keyboard (P1).
- List import: a file that could not be read did nothing (P2).

## Affected files
- New: `AddPlaylistParts.kt` (page, ways, problem box, result, steps), `ImportFlowLogic.kt`, `CountryTagLogic.kt`, `DictT392.kt` (16 languages); tests `CountryTagLogicTest`, `ImportFlowLogicTest`, `DictT392Test`; `docs/redesign/tools/SetupShotTest.kt.txt`.
- Changed: `AddPlaylistScreen.kt` (one layout for TV and touch, one phone card), `AddPlaylistRestoreUi.kt`, `AddPlaylistStepLogic.kt` (result page), `ContentChoiceScreen.kt`, `LoadingOverlay.kt`, `DiscoverIntro.kt`, `ListImportUi.kt`, `MainActivity.kt` (two lines), `Lang.kt`.

## Decisions (maintainer away, recommended solution taken)
- The phone is the first way and has the cursor on TV and tablet with a network. Without one, and on a phone, typing here is first.
- Progress, errors and result only read what the load reports already. `PlaylistStore`, `XtreamApi`, `StalkerApi`, the M3U parser and the phone routes are untouched.
- Countries replace the languages in the first step. The answer is still the set of categories left out, so the stored form, "Choose content" and the phone page are unchanged. When a name shows only a language, the row is the language: every category that had a language tile before still has a row.
- The hint at the switches says that IPVIO keeps only what is on and that the download is not always shorter, because that is what the code does today.
- The quiet way to the simple mode is on the result page after the very first playlist, not on the first screen: without channels the mode has nothing to show. It opens the settings with the preview.
- No duration on the result page (the load does not keep it). After "Change selection" on a stored list the numbers are left out, because they are not counted again.

## Not built (needs work in the load or in stored data; not done at night)
1. **Load types separately** (skip requests for switched-off types in `XtreamApi.write` and `StalkerApi.write`). Risk: the checks for an incomplete list (`missesCategories`, `vodViaApi`) would take what is missing on purpose for an error and load everything again, also for playlists in use.
2. **Load one missing type again**, and keep what arrived when one type fails. Today a failed type fails the import and the old list stays; changing that touches the protection of the stored list.
3. **Country as a stored rule** (`pl_country_<hash>`), so new categories of a country that was left out stay out, and new countries are reported. New stored data that decides what a later update drops.
4. **Choice in backup and transfer.** Changes the backup content.
5. Reading `tvg-country` and country tags in channel names (parser). Same names for channels and movies in `categoryChoices` are still one entry.
6. Countries on the phone page of the content choice; it still groups by language and code.

## Data
No new stored keys, no changed format. A type switch set back to "all on" is now stored for a playlist that is not saved yet; a saved playlist keeps its own setting. "Change selection" after an empty result clears the choice only for a playlist that is not saved.

## Audit after the change (impeccable audit, native; from code and pictures, no device): 17 of 20
| Dimension | Score | Finding |
|---|---|---|
| Accessibility | 3/4 | Tiles, switches and modes report role and state, a problem is announced, state never by colour alone, no text below 15 sp. A filled field has no visible label (as in the whole app). |
| Performance | 3/4 | No animation in the tiles, plain page on a weak device. Countries are read once per question; with thousands of categories this runs on the main thread. Not measured. |
| Theming | 4/4 | No new raw colour or radius. |
| Conformance | 4/4 | Back always leads one step back, 48 dp on touch, one main action per page. |
| Adaptivity | 3/4 | TV, phone in landscape, mirrored and weak device drawn. Tablet, portrait, open keyboard and long languages not drawn. |

Onboard, clarify and polish: one sentence per way, cause and next step in every error, "1 category", focus returns to the country whose categories were open, the empty phone card without a network takes only its own height.

## Checks
See `docs/redesign/STATUS.md`, package 7b. Not run: device.
