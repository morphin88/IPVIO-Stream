# T-397 Focus look setting and loading sign (feedback task F1)

Status: implemented, checks run here, **not device tested**.

## Goal

1. A setting "Focus" under Design and colour with "White" (default), "Accent colour" and "Outline only".
2. The four-key loading animation only while a playlist is added; a small turning circle everywhere else.

Source: `docs/redesign/FEEDBACK-1.md`, task F1 (approved by the maintainer).

## How it works

- `FocusLogic.kt` (pure): the three values, the fill, and `onWhite`, which turns any colour into a readable one for the white fill (white and greys become the dark inks, accent and status colours are darkened in their hue). Measured against `0xE6E6E6`, because Compose's default focus indication lays 10 percent black over a focused element.
- `KeyLook.kt`: `focusFill`, `focusOutline`, `FocusInkScope`, `focusTint`, `LogoPlate`, `focusColors`, `keyButtonColors`. `Text`, `AppIcon`, `PlayerIcon`, `MenuIcon`, `FilterIcon` and `KeyProgress` read the scope, so no screen chooses dark colours of its own.
- Stored as `look_focus` in `ipvio_settings` (new key). Missing = White. Part of the backup (whole file), of the reset of Design and colour (`SettingsResetLogic`), of undo (`StudioValues`) and of the settings search. No existing key changed.
- `LoadKeys.kt`: `LoadingCircle` (appears after 350 ms, player 500 ms), `LoadingLine`. `KeyLoader` stays on the playlist loading screen and on "reading categories" during adding.

## Files checked for own focus drawing or fixed light colours

Changed: `KeyLook`, `Components`, `Dropdown`, `Header`, `Sidebar`, `TopTab`, `CategoriesScreen`, `LiveTab`, `SettingsHub`, `SettingsTabs`, `QuickPanel`, `StudioRows`, `StudioPages`, `StudioValues`, `Ui`, `AddPlaylistScreen`, `AddPlaylistParts`, `PlayerControls`, `PlayerGuide`, `PlayerLive`, `PlayerArchive`, `PlayerOverlays`, `PlayerIcons`, `KeyPad`, `KeyPress`, `Boomer`, `BoomerExit`, `DetailScreen`, `DiscoverFlow`, `DownloadUi`, `EpgPicker`, `GuideSearch`, `HomeParts`, `HomeScreen`, `SearchScreen`, `ArchivePage`, `LoadingOverlay`, `BrowseScreen`, `SportBar`, `SportUi`, `SportTeam`, `Profiles`, `AppWindow`, `AppIcons`, `FilterIcons`, `Lang`.

Looked at, no change needed: picture cards with their white frame (`Components.PosterCard`, `HomeParts` tiles, `HomeScreen` wide card, `CastUi`, `SearchScreen` sport and person cards, `MultiView`), the timeline of the player, the colour swatches of the studio, `AppearanceStudio`, `Billboard`, `FocusPark`, `FocusZoom`, `Nav`, `MainActivity`, `SportHub`, the Sports Hub pages that take their ink from `hubHi`/`hubLow`/`hubMark` (handled in `HubKey`).

## Decisions (no maintainer question, recommended option taken)

- The main button also turns white on focus in the white look (as in the DEV version); with the other two looks it keeps the accent and gets a white ring.
- Outline only uses a 3 dp white ring, like the frames of pictures.
- "Reading categories" belongs to adding a playlist and keeps the four keys.
- The reload status in Settings > Playlists is not "adding" and shows the circle.
- The player shows the bare circle without the plate and without the word "Loading", as in the DEV version.

## Checks

- `testDebugUnitTest` and `assembleDebug`: passed (run in the cloud container).
- `behaviour-check.sh`: 0 missing. `ui-check.sh`: nothing over baseline. `focus-check.py`, `untranslated-check.py`: 0 findings. `protected-check.sh origin/dev`: no change.
- Pictures of the real app code (own check only): all three looks over start page, detail pages, Live TV, settings, studio, windows, player and TV guide; White also over Sports Hub, Boomer Mode, search and sidebar.
- Impeccable audit (native) of the changed parts: no open finding; one improvement made (colour mapping remembered).

## Open

- Not tested on a device (Fire TV, phone).
- Translations of the three new texts are by the assistant, not checked by native speakers.
- Not drawn: phone pressed state, weak device, Arabic/Hebrew with the white focus, Discover, downloads, Sports Hub team and match pages.
