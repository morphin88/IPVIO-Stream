# T-656: Settings tabs, trailer tab and "more tabs" arrows

Status: implemented, **not device tested**. Asked for by the maintainer for release 1.6.

## Goal

The last tab of Settings > Genres & categories was off screen and invisible. Long settings pages are split into tabs.

## Acceptance criteria

- A tab row wider than the screen shows a small arrow on each side where tabs follow (pattern of the season row, T-633).
- The long pages have tabs; all trailer settings are on a tab "Trailer".
- No setting key, default or behaviour changes; settings search opens the right tab; focus and Back as before.
- The trailer texts name the Xtream exception to "needs a TMDB key".

## Tabs (English names)

| Page | Tabs |
|---|---|
| General | At startup, Controls, Trailer, DNS & VPN |
| Audio & subtitles | Audio, Subtitles, Subtitle style |
| Live TV & guide | TV guide, Channels, Controls, Rewind and record, Reminders |
| Playlists | Playlists, Content languages, Update automatically |
| API keys | TMDB & OMDb, Subtitles, MDBList |

Unchanged: Player, Genres & categories, Memory, Sports Hub and Backup had tabs already; Language & Region, Parental control,
Profiles, Discover, Diagnostics, Updates and the rest stay one page.

## Trailer hint

Verified in the code: without a TMDB key `MetaRepo.extended` returns `providerMeta`, whose `trailerKey` comes from the Xtream
field `youtube_trailer` (`ProviderLogic.infoOf`), for movies and series, on the detail page and on Home.

## Affected files

New: `SettingsTabLogic.kt`, `DictT656.kt`, two tests. Changed: `SettingsTabs.kt`, `SettingsHub.kt`, `SettingsExtra.kt`,
`LiveSettingsUi.kt`, `DetailScreen.kt` (season arrow uses the shared `MoreArrow`), `Lang.kt`. Not touched: phone remote files (T-655).

## Risks

- Focus and scrolling of the new tabs and arrows can only be judged on a device.
- Translations of the new texts are written by the assistant, not checked by native speakers.
- Old menu paths in What's new notes and texts name the page only; they stay right but not the tab.

## Manual test steps (Fire TV or Android TV; then phone and tablet)

1. Settings > Genres & categories: an arrow stands right of the tab row. Right to "Clean up titles": the right arrow goes, a left one shows.
2. A page whose tabs all fit: no arrow, the row starts at the left edge.
3. Every tab in the table: open it, go Down to the last control, Up returns to the tab row, Left/Right reaches every tab.
4. Back from any tab goes to the settings overview, the cursor on the tile of the page.
5. General > "Trailer": switch both on; a title page and Home play trailers as before. Without a TMDB key, with an Xtream
   playlist whose provider sends YouTube trailers: the trailer still plays.
6. Settings search: "trailer", "prefix", "timeshift", "reminder", "OMDb", "Google Drive": OK opens the page on that tab, the tab is on screen.
7. Playlists: edit, reload and "Edit with phone" work on the first tab; a button on "Content languages" opens Genres & categories.
8. API keys: "Save and check" below the tabs works on each tab; "Enter on phone" still fills the fields.
9. "Reset this page" at the end of a page resets the whole page as before.
10. Phone upright and tablet: tab rows swipe, arrows show only when a row does not fit. Arabic or Hebrew: arrows point outwards.
11. Series page with ten or more seasons: the arrow behaves as before (B-954).

## Test results

- `testDebugUnitTest`: 4,834 tests, 0 failed, 3 skipped. `assembleDebug`: successful.
- behaviour-check, ui-check, focus-check, untranslated-check: clean.
- **Not device tested, no emulator run.**
