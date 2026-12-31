# Settings overview

What every function does, with its default: [FUNCTIONS.md](FUNCTIONS.md). Step-by-step guides: [HOW-TO.md](HOW-TO.md).

All settings are on the **Settings** tab of the sidebar. They are grouped into tiles.

| Tile | What it does |
|---|---|
| General | Start screen, exit behaviour, autostart, landscape on phones, device performance (Automatic, Weak device, Strong device) |
| Language & region | App language (16 languages), clock format, time zone |
| View | Grid or cinema view, titles per row, default sorting, category view, with a live preview |
| Design and color | Style (seven styles: corners, card size, header, menu, home screen and background in one step; the colour theme stays), ready-made designs (complete looks and colour designs), colour theme, background, focus, fonts (Outfit, Inter, system), text and display size, animations |
| Menu | Position (left, right, top), text, order and visibility of the entries |
| Player | Seek steps, skip intro/credits, quality, 4K check, source fallback on broken links (and, optionally, another quality for stuttering live channels), buffer, automatic retries, live preview on the home screen, frame-rate matching, aspect ratio |
| Audio & subtitles | Preferred audio and subtitle languages, sound levelling (louder quiet channels, clearer speech, night mode; off by default), subtitle style, remember per title |
| Genres & categories | Automatic genres or provider categories, hide categories, smart categories (T-276d: off by default, needs a TMDB key, asks before it loads lists from TMDB, one switch per category, and "Anime hub" (T-276f: asks again with the higher number of requests; adds the menu entry "Anime"), and "Kids hub" (T-276g: asks with the counted number of requests; adds the menu entry "Kids"; "Highest age" 0/6/12/16, "Show titles without an age rating", both behind the profile PIN when they open the hub for more titles). Marks by hand are set on the title page ("Categories"); switches and marks are in the backup, the consent is not. Under each hub a switch hides its titles from Movies, Series, search and Home, off by default) |
| Live TV & guide | TV guide source, channel lists, reminders, rewind live TV (on-device buffer), recordings and their storage |
| Playlists | Add, edit, remove playlists, show several at the same time (playlist button per section), language filter, refresh interval or fixed time |
| Profiles | Per-person history, favourites and parental controls |
| API keys | Your own TMDB, OMDb, subtitle and MDBList keys, with a connection test; a red X behind a stored key deletes it after a question |
| Parental controls | PIN, hide adult content |
| Memory | Cache, history, resume points; one row leads to Downloads |
| Downloads | Download location, delete automatically, only on Wi-Fi, the list of downloads (also reached with **Settings** on the Downloads page of the menu) |
| Updates | Installed version, check for updates now, download and install, automatic check, own update address |
| Backup | Google Drive (backup, live sync), transfer to another device over Wi-Fi, backup file |
| Discover | Suggestions by mood and time: switches, taste profile, history |
| Import & Trakt | Trakt, Letterboxd, MyAnimeList |
| Sports Hub | Sports, competitions, alerts, tabs |
| Simple Mode | Very simple screen with large tiles, optional PIN when leaving |
| Customize home | Start page style, card size and pictures, rows and widgets, with a live preview |
| Help | Small button on the overview: QR code and address of the help website with all guides (T-481) |
| Diagnostics | Status and troubleshooting information |
| About | Version and sources; one row leads to Updates |

## API keys
Step-by-step instructions for the free TMDB and OMDb keys are in the [README](../README.md#your-own-api-keys-optional). Enter them under *Settings > API keys* and press **Save and check**. Without keys the app uses the information of your Xtream provider.

## Device performance
*Settings > General > Device performance* (T-070). **Automatic** (default) uses the plain version by itself on devices with
little memory (about 1.5 GB or less). **Weak device**
switches off the animations, the background picture behind the home rows, the running slideshow bar, the poster preview and
the focus shadow, uses smaller card images and a small image cache, builds the search index only when the search opens and
does not keep the home screen under a detail page. **Strong device** switches everything on, also on devices with little
memory. The player buffer always follows the device's memory. The animation choice under *Design and color* is kept and
applies again when you leave "Weak device".

## Typing on a TV
Use the phone import: *Add playlist > Enter it on your phone* shows a QR code and an address; open it on a phone in the same Wi-Fi and type the login there.

## Several playlists at once
Choose the playlist button at the top of Movies or Series, or *Playlist* in the category list of Live TV, and tick the playlists; each section has its own choice. Movies and series appear together: the same movie only once,
the same series as one series whose episodes have several sources. Filter by **Source** in Movies and Series; in Live TV
the **Source** entry at the top of the category list switches between all playlists and a single one.

## Rewind and record live TV
*Live TV & guide > Rewind live TV* keeps the running channel in a buffer on the device (256 MB – 2 GB). Pause without
missing anything, jump back with the rewind keys or "30 s back", and return with "Back to live". The round Record button in the
player records the current show until its end in the TV guide (from its beginning if it is still in the buffer).
Recordings are listed under *Live TV > Recordings* and in the settings, where you can also choose internal storage or a USB stick.

## Channel logos

Settings > Live TV: "Add channel logos": Off (default), Missing only, All known channels. Source: iptv-org (channel and logo lists, refreshed weekly). "Own logo" in the channel menu takes a picture address; blank removes it. SVG pictures are skipped.

## Open channel data

Settings > Live TV and Settings > Parental controls: "Use open channel data", off by default. Adds genres and adult marks of iptv-org to the app's own detection for live channels (list refreshed weekly). With a PIN and hidden adult content it can only be switched off under Parental controls.

## Network folder for recordings

Settings > Live TV: WebDAV folder with basic login (digest login and SMB are not supported). Copies after a recording, only on unmetered networks.

## Planned recordings

Hold OK on a later programme in the TV guide > "Record". The list is under Settings > Live TV with the recordings. Stored on this device only; the stream address is encrypted with the Android keystore (devices without one cannot plan).

## Picture-in-picture

Settings > Player: "Picture-in-picture when pressing Home", off by default; shown only where Android supports it. The player menu offers the same window at any time. Not in the Kids profile or with adult or private content.

## Own servers

Settings > Playlists > "Own servers": Jellyfin, Tvheadend and the WebDAV folder for recordings (the same setting as under Settings > Live TV).

## Football field

On by default, key `field` in `ipvio_sportset`. Settings > Sports Hub, player menu of live channels.

## Tidy up the playlist

Settings > Playlists. A guided tour over the Live TV list; hides categories and turns on existing switches only after "Apply". "Undo the clean-up" reverts it. Per profile.

## Public TV guides

Settings > Live TV, TV guide. Off until a country is chosen (at most 3). Source: epgshare01.online. Only fills channels that the provider's and the own guide left empty; the provider's short guide goes first.

## Time zone of the provider's guide

Settings > Live TV, TV guide: "Correct the TV guide's time zone automatically", on by default. Compares the provider's XMLTV with the short guide of up to 8 channels once in 12 hours; moves it only when two channels agree. Not for own guides. A per-channel offset (#555, point 4) does not exist yet; it would apply on top.

## Automatic reminders

Settings > Live TV, reminders. Names are matched as whole words against programme titles of the loaded TV guide, optionally also descriptions. Searched while the app is open: after a guide load, after a change and every 30 minutes. Names are stored per profile and are part of the backup.

## Event times from channel names

Settings > Live TV, off by default. For channels without a guide: a name such as `NCAAB 001 | TEAM A @ TEAM B | 12.18 11:00 AM` is shown as a programme (3 hours assumed) and listed under "Events by time". "Time zone of channel names" applies to names without one (default: the app's time zone). Numeric dates that could be read both ways are read month first with AM/PM or a US zone, else day first.

## Transfer to another device
*Backup > Phone (Wi-Fi) > Start transfer over Wi-Fi* shows an address and a code. On the old device download the backup on your phone
(optionally with playlists), on the new device start the transfer as well and upload the file. Optional: Google Drive
(see [GOOGLE_DRIVE.md](GOOGLE_DRIVE.md)). *Diagnostics > Open on phone* shows the last crash report so you can copy it on the phone.

## Playback tuning
*Settings > Player > Network and frame rate* and *Source & quality* (T-222). All stored device-wide in `ipvio_playback`;
the defaults keep the behaviour of earlier versions, and resetting the player settings restores them.

| Setting | Values | Default | Key |
|---|---|---|---|
| Automatic retries | Fewer (movies and series 1, live 20, stuck buffering 1), Normal (3, 50, 2), More (6, 100, 4) | Normal | `retry_level` |
| Live preview on the home screen | on, off | on | `home_preview` |
| Larger read-ahead for movies (beta) (T-719): up to 128 MB more of a movie or episode in working memory; Android 8.1 and more than 3 GB, otherwise without effect; from the next title | on, off | off | `read_ahead` |
| Sound output (T-379c, under Source & quality) | Automatic, Always decode in the app (prefers the FFmpeg decoder, no passthrough; from the next channel) | Automatic | `sound_mode` |
| Match frame rate (T-379f) | Off, Only seamless (the old switch, `auto_fps` in `ipvio_settings`), Always (short black picture; new key `fps_always`, counts only with matching on) | Only seamless | `auto_fps`, `fps_always` |
| Live TV: other quality on stutter (shown while "Switch source on trouble" is on) | on, off | off | `live_fallback` |
