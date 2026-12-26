# T-491: Where is the cursor among two buttons (feedback round 3, H2)

Status: built, checked in pictures, **not device tested**. Ordered by the maintainer after the device test; the change to the design system is approved.

## Goal

In the window "Load lists from TMDB?" "Cancel" (white, with the cursor) and "Agree and load" (green, without) looked equally strong. It must be clear at once where the cursor is.

## Solution

As proposed in the task, no better variant found: only the button with the cursor is filled, with a ring (gap) and the small scale-up; the main button of the same group steps back to a dark key with accent text and edge. `KeyGroup` (`KeyLook.kt`), rules in `KeyGroupLogic.kt`, described in `docs/DESIGN.md` section 3.

Also changed on the way:
- A removing button (`PillButton(danger = true)`) is never the filled one and stays red on the white focus. The armed "Wirklich?" confirmation was accent green before; it now keeps the red and the focus look.
- A window is one group as a whole (not only its button line), so its main button also steps back while the cursor is on a row above it.

## Places with a main button next to another one

| Place | Group |
|---|---|
| Every window and confirmation (`AskDialog`, TMDB consent, update, downloads, playlist editing, list name, reminder, "What's new") | `WindowCard`, `WindowButtons`; reminder bar in `LiveTab.kt` |
| Big picture on Home, Movies, Series | `HomeScreen.kt` |
| Title page: buttons and option rows; "episodes could not be loaded" | `DetailScreen.kt` |
| Trailer view ("Play", "Stop trailer") | `TrailerView.kt` |
| Search, Discover (title, welcome, intro) | `SearchScreen.kt`, `DiscoverScreen.kt`, `DiscoverFlow.kt`, `DiscoverIntro.kt` |
| Playlist: add (ways, manual entry), countries and languages, slow-load hint, errors | `AddPlaylist*.kt`, `ContentChoiceScreen.kt`, `LoadingOverlay.kt`, `HomeScreen.kt` |
| Sports Hub: game page, channel page, featured game | `HubPageFrame`, `SportUi.kt` |
| Settings: boxes, button rows, apply bars, PIN, VPN, DNS, update card | `SettingBox`, `PillRow`, `SettingsHub.kt`, `VpnSettings.kt`, `NetSettings.kt`, `UpdateCard.kt` |
| Simple mode: start page, series page, leaving | `Boomer.kt`, `BoomerExit.kt` |

Shared buttons that follow: `KeyButton` / `HeroButton`, `DetailPill`, `PillButton`, `ConfirmPill`, `SmallPill`, `FocusButton`, `ListButton`, `WayRow`, `BoomerButton`, `TrailerViewKey`.

## Checks (23 Dec 2026)

- `testDebugUnitTest`: 3653 tests after merging the other round-3 tasks, 0 failed. `assembleDebug`: ok.
- `behaviour-check`: 0 missing after the B-102 marker was moved. `ui-check`, `focus-check`, `untranslated-check`: no findings. `protected-check`: see the report.
- Pictures (Roborazzi, throwaway test): TMDB window and delete window with the cursor on each button, big picture and title page, all in the three focus looks; yellow accent with the weak device; largest display size; phone in landscape.
- No new texts.

## Open

- Player (`PlayerControls.kt`) not changed: protected area. Its accent Play / Pause key stands next to the focused keys; needs the maintainer's decision.
- Not seen in pictures: Sports Hub, Simple mode, settings pages, setup pages.

## Device test steps (TV remote)

1. Settings > Genres & categories > "Smart categories": switch a hub on, in the window move between "Cancel" and "Agree and load". Only the one with the cursor is filled and has the ring.
2. Delete a list or a playlist: move to "Delete"; it stays red.
3. Home: move from "Watch now" to the info key; "Watch now" turns dark with an accent edge. Same on a movie page across the whole button row.
4. Repeat 1 and 3 with Settings > Design and color > Focus "Accent colour" and "Outline only".
5. Sports Hub game page, Simple mode "Do you want to leave", "Add playlist": the same.
6. Phone or tablet: main buttons stay filled.
