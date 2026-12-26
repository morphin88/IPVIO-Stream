# T-476 Sidebar centred, "Downloads" in the menu, search X, QR code for playlist editing (feedback task G7)

Status: implemented, checks run here, **not device tested**.

## Goal

Source: `docs/redesign/FEEDBACK-2.md`, task G7 (ordered and approved by the maintainer). Register B-600 to B-604.

## Causes and changes

- **Sidebar:** since T-398 removed the logo the column started at the very top. `SidebarFitLogic.topSpace` puts the group in the middle; the entry column now scrolls on TV too, only when even the smallest step does not fit. The top bar centres its entries.
- **Downloads:** the sidebar hid the entry until a download existed (T-052a), whatever the menu setting said. The gate is gone, so `menu_hidden` alone decides (no key changed, no migration). The sidebar still asks `DownloadStore.hasAny` once, because that call starts the download engine (T-095). No style and not the simple mode changes `menu_hidden`; the simple mode has its own screen.
- **Search X:** the key was only composed while there was text, so clearing removed the focused element and the focus fell into the sidebar. It now stays (`SearchClearLogic`). Same symptom fixed for "Clear history". The field keeps its text clear of the X (`Field`, hint padding with `trailing`).
- **Playlist editing on the phone:** `PhoneEditDialog` showed address and code only. It now has the QR code. Routes, parameters and the code check are unchanged.

## Addendum: "I start a download and see none"

- **Menu entry:** hidden by the gate above, whatever the menu setting said.
- **Stored downloads unknown after a start:** Media3 reads them after the engine start and reports no change for them; the app did not listen for `onInitialized`. Seen with the real engine on the build machine: entries in the engine, `progress` empty, no redraw. Effect: entry hidden, page empty until something changed, "Download" on a stored title. Present in the DEV state too (`DownloadStore.kt` was unchanged). Fixed with `DownloadLoadLogic`.
- **Start itself:** `enqueue` → service → engine → list works on the build machine; the new entry has progress 0 at once. Whether the file really loads on the device is **unverified**.
- Not changed: an episode started with the menu key before the provider notice was ever accepted shows only a hint and starts nothing (as in DEV); the series button "Download" asks the notice itself. `DetailScreen.kt` unchanged.

## Addendum 2: a started download and the entry stays away

- **Button to store:** movie, "Pick episodes" and "Pick season" pressed with remote keys on the detail page (Robolectric, real engine): each one creates its downloads (1, 1, 6). Compared with `origin/dev`: the buttons call the same `enqueue` / `startEpisodeDownload`; service, storage place and notice are unchanged. No loss by the redesign found.
- **Found (also in DEV):** `DownloadManager.currentDownloads` leaves failed downloads out, and nothing else listed them. A download the provider refused vanished from the page; "Retry" could never appear. `DownloadStore` now keeps the failed ones from the engine's index.
- **Silent cases closed:** an episode that could not be queued said "started" and nothing followed; a movie had no confirmation; a failure had no reason. Failures and waiting are named (`DownloadFailureLogic`, texts in `DictT476.kt`).
- **Not explained:** why the menu entry stayed away right after a start on the device. With the code of that build a queued download should have shown the entry until it failed (it stayed) or until the app was closed (it was gone). The menu no longer depends on it.
- **Open, not changed:** "Delete automatically after N days" also filters `currentDownloads` for finished downloads and therefore probably never deletes anything (present in DEV).
- **Unverified:** real provider, real storage, the download service on Fire TV. `DetailScreen.kt` unchanged.

## Other search fields

Category search, Live TV channel search and TV guide search have no X that disappears (their "clear" key is part of the keyboard). The Sports Hub team search (task G4) has no X either. The settings search belongs to G6.

## Places that offer "with the phone"

| Place | QR code |
|---|---|
| Add playlist: card, large view, playlist file | yes |
| Add playlist: restore a backup | yes |
| Content choice (languages, categories) | yes |
| Settings > Playlists: edit on the phone | **added here** |
| Settings > API keys | yes |
| Settings > Backup: phone (Wi-Fi), Google Drive sign-in | yes |
| Settings > Diagnostics | yes |
| Settings > VPN | yes |
| Settings > list import and Trakt | yes |
| Phone search / remote (sidebar, search key "Phone") | yes |

## Checks

See the report of the session. Pictures (Roborazzi): start page with default, few and all 14 entries, menu right, at the top, weak device, phone landscape, search before and after OK on the X (TV and phone), playlist editing window (TV and phone). The QR code in both pictures was decoded with OpenCV to the shown address. The network address in these pictures is invented (the build machine has none).

## Open

- A single search removed by holding OK on its chip still removes the focused chip (not part of this task).
- With the menu at the top and very many entries the bar scrolls sideways, as before.
