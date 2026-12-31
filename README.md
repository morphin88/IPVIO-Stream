# IPVIO Stream

**A free, open-source IPTV player for Android TV, Google TV and Amazon Fire TV.** Built for the TV remote: live TV with TV guide and rewind, movies, series, sports and favourites, from your own playlists. It also runs on Android phones and tablets.

**[Website and app preview](https://emrodev.github.io/IPVIO-Stream/)** · **[Help guides in 10 languages](https://emrodev.github.io/IPVIO-Stream/help/)** · **[Community on Reddit: r/ipvio](https://www.reddit.com/r/ipvio)**

![IPVIO Stream home screen](docs/screenshots/home-hero.jpg)

> **IPVIO Stream is free and open source, and it stays free.** No ads, no subscription, no paid unlock. Donations are voluntary (see [Support the project](#support-the-project)).

> **IPVIO Stream does not provide any content.** It contains no channels, playlists, films or series. It is only a player for playlists that **you** add (Xtream Codes login, M3U address or file, or Stalker portal). Only use sources you are legally allowed to use.

**A note from the developer:** I try to keep everything free for myself too. Some features may therefore never come, if they would cost money to run (for example a paid server or a paid service). That is a deliberate decision.

---

## Quick start

**Downloader code (Fire TV / Android TV):** `4200542`

1. Install the **Downloader** app on your device, open it, enter the code `4200542` and download the APK.
2. Allow **Install unknown apps** for Downloader when asked, then install.
3. Start the app, choose **Add playlist** and enter your Xtream login, M3U address or Stalker portal.

Or download the APK directly: [IPVIO-Stream.apk (latest release)](https://github.com/Emrodev/IPVIO-Stream/releases/latest/download/IPVIO-Stream.apk)

**Requirements:** Fire TV, Google TV, Android TV, an Android box, phone or tablet with Android 7.0 (API 24) or newer. No account or registration needed. There is no version for Samsung Tizen, LG webOS or Apple TV.

**If the install fails:** check that the device has enough free space, that the download finished completely, and that the APK comes from the official release. An APK signed by someone else cannot replace the installed app without removing your data. More in the [FAQ](docs/FAQ.md).

Adding a playlist with the TV remote is slow? Scan the QR code under *Playlists > Enter on phone* with your phone and send the link, the Xtream login or a playlist file to the TV. Details: [docs/PHONE.md](docs/PHONE.md).

---

## New in 1.6

- **A new look** on TV, phone and tablet, with eight ready-made designs and a live preview while you change it.
- **Live TV:** channel search, a "New" category, rewind by time (up to 4 hours) and your own fallback channels.
- **Kids and Anime hubs** and 53 smart categories such as "Heists" or "Time travel" (with your own TMDB key).
- **A much better phone remote**, a reworked Sports Hub, a new first setup and a guided Discover.

All changes: [release notes 1.6](docs/release-notes/v1.6.md) and [CHANGELOG](CHANGELOG.md).

---

## Key features

- **Live TV with TV guide.** Categories, favourites and your own channel lists, "Search channels", a timeline TV guide with preview, and reminders with notification.
- **Rewind live TV and record.** Pause and rewind the running channel with an on-device buffer (256 MB to 2 GB, or 30 minutes to 4 hours), and record the current show. Not for HLS streams.
- **Catch-up.** Watch from the beginning or the archive, if your provider supplies it.
- **Movies and series.** Rows like *Continue watching*, *Top 10 today* and *Because you watched*, a category view or cinema view, filters by genre, year, rating, country and language. Seasons and episodes side by side on the series page.
- **Discover.** Answer four questions and get up to five suggestions from your own playlist (with your own TMDB key).
- **Kids and Anime hubs, smart categories.** Optional extra menu entries and collections built from your playlist.
- **Sports hub.** Games on now and coming up, schedule, tables, your teams, an archive, and the channels in your playlist that show a game.
- **Several playlists at once.** Tick them in the playlist button of Movies, Series and Live TV. The same title appears only once.
- **Downloads.** Save movies and episodes on the device, a USB stick or SD card and watch without internet.
- **Player.** Audio and subtitle choice (remembered per title), online subtitle search, AC3/E-AC3/DTS sound, skip intro and credits, next episode automatically, other source or quality when a stream fails. HLS, MPEG-DASH and MPEG-TS.
- **Profiles and parental controls.** Up to five profiles with their own favourites, history and downloads. Parental controls with a PIN.
- **Live sync over your own Google Drive.** Favourites and history follow you between devices. Details below.
- **Your phone as the remote.** Remote control, keyboard, search and setup in the phone browser. Details below.
- **Backup, transfer and updates.** Back up to a file or Google Drive, move to another device over Wi-Fi, and update inside the app.
- **Look and feel.** Eight ready-made designs, seven styles, colour themes, backgrounds, own colours, fonts, text and display size, menu left, right or top. 16 languages, see [Languages](#languages).

---

## Cool features

These are the things that make IPVIO Stream different. Most of them are on by default or one setting away.

### Live sync between your TVs (Google Drive)

Your favourites and history follow you from one device to another, automatically. Turn it on under **Settings > Backup > Google Drive** on each device. Live sync and the daily backup are separate switches. Sign in on the TV with the code it shows, and confirm on your phone at google.com/device; this works on Fire TV too. The app only sees the folder it creates itself in your Drive. Playlists and your API keys are optional, and they are encrypted with a sync password you choose. The parental-control PIN never leaves the device. Full description: [docs/GOOGLE_DRIVE.md](docs/GOOGLE_DRIVE.md).

### Your own API keys for posters, ratings and subtitles

You can add free keys yourself: TMDB and OMDb for posters, descriptions, cast and ratings, MDBList for extra ratings and lists, and SubDL or OpenSubtitles for subtitles. Enter them under **Settings > API keys** and press **Save and check**. Without keys the app still works: Xtream providers supply the data. Instructions are in the [API keys section](#your-own-api-keys-optional) and in [docs/SUBTITLES.md](docs/SUBTITLES.md).

### Search for subtitles in the player

*Audio & subtitles > Search subtitles online* searches SubDL and OpenSubtitles, lets you pick a file and attaches it to the running stream. A subtitle you chose once is attached automatically the next time.

### Simple Mode

A very simple interface for people who just want to watch: at most three big areas (TV, Continue watching, Movies and series), no menu and no search. Set it up under **Settings > Simple Mode**. In the player, Up and Down change the channel. Leave it with **Exit Simple Mode** or by holding Back for 10 seconds; the PIN is optional.

![Simple Mode](docs/screenshots/simple-mode.jpg)

### Your phone as the remote

Scan a QR code on the TV with your phone (same Wi-Fi). No app needed on the phone. The phone asks once for the 6-digit code shown on the TV, and again after the app was restarted.

- **Quick setup:** send an M3U link, an Xtream login, a Stalker portal or a playlist file from the phone to the TV.
- **Phone search:** search movies, series, live channels, sports and the TV guide, and start them on the TV.
- **Remote control:** arrow keys, touchpad, volume, channels, "Now playing" with seek bar, audio and subtitle tracks, online subtitle search.
- **Keyboard:** type into input fields on the TV with your phone keyboard (not passwords and PINs from the TV to the phone).
- **Setup:** manage playlists and categories, choose favourite teams, import Letterboxd, MyAnimeList or Trakt lists, paste API keys, back up or restore.

Full description: [docs/PHONE.md](docs/PHONE.md).

### Picture-in-picture and multi view

Show a second channel as picture-in-picture or side by side, or watch up to four live channels at once with **Multi view** (one of them has sound). Each picture needs its own connection, and many providers allow only one or two.

### Import your lists

Export your data from **Letterboxd**, **MyAnimeList** or **Trakt** and import it. Watched titles and watchlists are matched against your playlist.

### Voice search

Say the title instead of typing it with the remote.

### Your favourites in your order

Sort your favourite channels, movies and series by hand: press the menu key (or hold OK) and choose *Move up*, *Move down* or *Move to top*. The order also decides the zapping order in Live TV.

### Automatic genres

Without a provider category list, the app detects genres in the background and builds genre rows for you.

### Try it without a playlist

On the first start you can continue without a playlist. The app opens a demo mode with sample channels, movies and series, so you can explore the interface first. Nothing is saved, and the samples disappear as soon as you add a real playlist.

---

## Languages

IPVIO Stream is available in 16 app languages. Choose one under **Settings > Language & region**. *Automatic (device)* follows the language of your device; if the device language is not supported, the app shows English.

Deutsch (German) · English · Türkçe (Turkish) · Bosanski (Bosnian) · Hrvatski (Croatian) · Srpski (Serbian) · Español (Spanish) · Français (French) · Italiano (Italian) · Nederlands (Dutch) · العربية (Arabic) · Polski (Polish) · 简体中文 (Simplified Chinese) · Português (Brasil) (Brazilian Portuguese) · עברית (Hebrew) · Українська (Ukrainian)

Ukrainian is almost complete: a few texts still show English. Some newer texts are not yet reviewed by a native speaker (see [Known limitations](#known-limitations)).

---

## Good to know: remote control

### Live TV (playing a channel)

| Button | What it does |
|---|---|
| **Left** | Opens the channel list |
| **Up / Down** | Zap to the previous / next channel |
| **Right** | Opens the TV guide |
| **Number keys** | Type a channel number and press OK |
| **0** | Jumps back to the last channel |
| **Red button** | Records the current show (until its end in the TV guide) |

### Lists and cards

- **Long OK** (hold about 0.35 s) or the **menu key** on a card opens a menu. A short OK still opens the title or channel.
- On **favourites**, the menu holds Move up, Move down and Move to top. In the Favourites tab it also holds *Remove from favourites*. Fire TV remotes have no menu key: use long OK there.
- Long OK on a series page marks an episode as seen.

### Movies and series (playing a title)

- **Left / Right** seek back and forth (step length in *Settings > Player*).
- **Number keys 0 to 9** jump to 0 % to 90 % of the movie.

### Sidebar and menu

- **Settings > Menu**: menu left, right or top, icons only or with text, order of the entries, and hide the ones you do not use.
- **Quick settings** (last button at the top) change the current page: Home, Movies, Series, Categories, Live TV, TV guide and Sports Hub.
- **Favourites** (heart) are channels, movies and series you starred. **My list** (bookmark) is for movies and series you want to watch later; it is not used for live channels. **History** (clock) is what you watched recently.
- **Search** and the **TV guide (EPG)** are hidden in the sidebar by default. Search is in the header. You can show the TV guide again under *Settings > Menu*.

### Settings and resets

- Every settings page has its own reset button at the bottom. It resets only that page.
- *Settings > Reset all* resets all settings. Playlists, favourites, history, resume points, API keys, the parental-control PIN, the custom TV guide address and reminders are **not** touched.

### On a phone

- The app starts in landscape; you can switch that off in the settings to use it upright. Tap the video to show the controls, double-tap left or right to skip, double-tap in the middle to pause.

---

## Screenshots

| | |
|---|---|
| ![Home](docs/screenshots/home-hero.jpg)<br>**Home**: rotating header and rows from your playlist | ![Live TV](docs/screenshots/live-tv.jpg)<br>**Live TV**: categories, channels and coming shows |
| ![TV guide](docs/screenshots/tv-guide-epg.jpg)<br>**TV guide**: timeline with preview | ![Player](docs/screenshots/player.jpg)<br>**Player**: recently watched channels and key hints |
| ![Movies](docs/screenshots/movies-screen.jpg)<br>**Movies**: category view as a poster grid | ![Cinema view](docs/screenshots/cinema-mode-categories.jpg)<br>**Cinema view**: one row of posters, details below |
| ![Movie page](docs/screenshots/movie-detail.jpg)<br>**Movie page**: ratings, playback and cast | ![Series](docs/screenshots/series-screen.jpg)<br>**Series**: header and popular series |
| ![Series page](docs/screenshots/series-page.jpg)<br>**Series page**: seasons and episodes side by side | ![Discover](docs/screenshots/discover.jpg)<br>**Discover**: suggestions from your own playlist |
| ![Anime hub](docs/screenshots/anime-hub.jpg)<br>**Anime hub**: optional menu entry with only your anime | ![Sports hub](docs/screenshots/sports-hub.jpg)<br>**Sports hub**: games on now and up next |
| ![Sports schedule](docs/screenshots/sports-schedule.jpg)<br>**Sports schedule**: games by day with channels | ![Profiles](docs/screenshots/profiles.jpg)<br>**Profiles**: who is watching? |
| ![Settings](docs/screenshots/settings-overview.jpg)<br>**Settings**: grouped tiles with search | ![Design and color](docs/screenshots/design-and-color-standard.jpg)<br>**Design and color**: live preview next to the settings |
| ![Your own look](docs/screenshots/style-top-menu.jpg)<br>**Your own look**: another design with the menu at the top |  |

**Phone remote**: the app is controlled from the phone browser on your Wi-Fi.

| Remote | Search | Setup |
|---|---|---|
| ![Remote](docs/screenshots/phone-remote-control.jpg) | ![Search](docs/screenshots/phone-remote-search.jpg) | ![Setup](docs/screenshots/phone-remote-setup.jpg) |

<sub>Screenshots show the app in English, as on the website. You can try more screens in the [click-through preview](https://emrodev.github.io/IPVIO-Stream/). Film artwork, channel logos and programme data belong to their respective owners.</sub>

---

## Your own API keys (optional)

The app ships **without any API keys**. You can add your own free keys under **Settings > API keys**:

| Service | Used for | Key |
|---|---|---|
| TMDB | posters, descriptions in your language, cast, trailers, automatic genres, smart categories, Anime and Kids hubs, Discover, episode info, similar titles | free, see below |
| OMDb | IMDb and Rotten Tomatoes ratings | free, see below |
| MDBList | Metacritic, Letterboxd and Trakt ratings on the detail page; your public MDBList lists as categories | free, see below |
| SubDL | online subtitle search | free, see [docs/SUBTITLES.md](docs/SUBTITLES.md) |
| OpenSubtitles | online subtitle search (limited free access) | see [docs/SUBTITLES.md](docs/SUBTITLES.md) |
| TheIntroDB | intro, recap and credits times | no key needed |

**Without keys** the app still works. With an Xtream Codes playlist it takes description, cover, rating, genres, running time and trailer **directly from your provider**. With a TMDB key it uses TMDB first and falls back to the provider when a title is not found. Keys are stored only on the device.

### Get a free TMDB key
1. Create an account at https://www.themoviedb.org/signup and confirm the e-mail address.
2. **Log in.** The API page shows "restricted" as long as you are not logged in.
3. Open https://www.themoviedb.org/settings/api (or: profile picture > Settings > API) and click **Request an API key**.
4. Choose **Developer**, accept the terms and fill in the form (application name e.g. "IPVIO Stream", type "Personal use", a short description; the URL can be your GitHub page).
5. Copy the **API Key** (the 32-character one, not the "API Read Access Token").

### Get a free OMDb key
1. Open https://www.omdbapi.com/apikey.aspx, choose **FREE** (1,000 requests per day), enter your e-mail address and a short reason (e.g. "personal media player").
2. You receive an e-mail with an 8-character key and an **activation link**. Click the link, otherwise the key does not work.

### Get a free MDBList key
1. Open https://mdblist.com and sign in (or create a free account).
2. Open **Preferences > API** and create a key.
3. Copy the key.

In the app, paste it under *Settings > API keys > MDBList (more ratings)* and press **Save MDBList key**. The detail page then also shows Metacritic, Letterboxd and Trakt ratings. Without a key nothing changes.

Under *Settings > API keys > MDBList lists* you can add up to 10 public MDBList lists, by address or by number. Each list appears under Movies and Series as a category "MDBList · name" with the titles that are in your playlist, refreshed once a day or with "Refresh lists now". The free MDBList account has a daily request limit; the app keeps results in a cache to stay within it.

### Enter the keys in the app
*Settings > API keys*: paste the key, press **Save and check** (a green "Key valid" confirms it) and restart the app once. Tip: type long keys with the phone import or a USB keyboard instead of the remote.

*This product uses the TMDB API but is not endorsed or certified by TMDB.*

*IPVIO Stream uses Trakt but is not endorsed or certified by Trakt.*

---

## Privacy and security

- **API keys** are stored only on the device. The MDBList key is encrypted on the device and is not part of backups.
- **MDBList** (optional): with a key, the app sends title IDs and list addresses to api.mdblist.com to get ratings and list items. Without a key nothing is sent.
- **Xtream backup servers** receive the login of their playlist. Add only addresses you trust.
- **Phone remote** pages use plain HTTP on your local network and are protected only by a 4-digit code shown on the TV. Use them only on your own, trusted Wi-Fi.
- **Cleartext traffic** is allowed in the app, because many IPTV providers serve their streams over plain HTTP.
- **VPN** (*Settings > General > VPN*): if the tunnel drops, traffic continues without the VPN. The optional "Kill switch" blocks the internet of this app while the VPN is not connected; it does not protect other apps or the device.
- **Own DNS server** (*Settings > General > DNS server*): plain DNS sends the names of visited hosts unencrypted. Use an https address for encrypted lookups. The setting does not cover the video stream.

- **Trakt** (optional): the app only reads your watch history and watchlist and never changes your Trakt account. IPVIO Stream uses Trakt but is not endorsed or certified by Trakt. Details: [docs/PRIVACY.md](docs/PRIVACY.md).

The full list of known items is in [docs/SECURITY.md](docs/SECURITY.md).

---

## Verify the APK

Every release APK is signed with the project certificate. The SHA-256 digest of that certificate is:

```
e447a64b67fa17ad8caf0372e93e8b52fc9809b9e4c17c75e8477538ebe8b560
```

To check a downloaded `IPVIO-Stream.apk`:

```
apksigner verify --print-certs IPVIO-Stream.apk
```

The line `certificate SHA-256 digest` must show the digest above. `apksigner` is part of the Android SDK build-tools.

Releases built by GitHub Actions also carry a build provenance attestation, which shows that the file was built from this repository by its release workflow. Check it with the [GitHub CLI](https://cli.github.com/):

```
gh attestation verify IPVIO-Stream.apk --repo Emrodev/IPVIO-Stream
```

Releases published before the attestation step was added have no attestation.

---

## Known limitations

- **Most changes in 1.6 are not tested on a real device.** The [CHANGELOG](CHANGELOG.md) marks them as "Not device tested".
- Additional sports competitions start switched off (*Settings > Sports Hub*). Competitions from TheSportsDB have no live minute and only the top of a table, and no team crests are shown for them.
- Free subtitle search access depends on the service. See [docs/SUBTITLES.md](docs/SUBTITLES.md).
- The VPN kill switch covers this app only and is not tested on a device yet.
- Ukrainian is almost complete: a few texts still show English. Newer texts in all languages are not yet reviewed by a native speaker.

---

## Community

- **Website:** [emrodev.github.io/IPVIO-Stream](https://emrodev.github.io/IPVIO-Stream/). App preview, installation and step-by-step help.
- **Reddit:** [r/ipvio](https://www.reddit.com/r/ipvio). Questions, news, tips and feedback from other users.
- **GitHub:** [Emrodev/IPVIO-Stream](https://github.com/Emrodev/IPVIO-Stream). Source code, releases and issues.

---

## Documentation

| Document | For |
|---|---|
| [HOW-TO](docs/HOW-TO.md) | Step-by-step guides for every task |
| [FAQ](docs/FAQ.md) | Short answers to common questions |
| [TROUBLESHOOTING](docs/TROUBLESHOOTING.md) | Problems, every error message and its fix |
| [FUNCTIONS](docs/FUNCTIONS.md) | All functions: where they are, defaults, limits |
| [PHONE](docs/PHONE.md) | Phone search, quick playlist setup by QR code, phone control |
| [SUBTITLES](docs/SUBTITLES.md) | SubDL and OpenSubtitles keys, step by step |
| [SETTINGS](docs/SETTINGS.md) | Overview of every settings page |
| [GOOGLE_DRIVE](docs/GOOGLE_DRIVE.md) | Live sync and backup over Google Drive |
| [FEATURES](docs/FEATURES.md) | Feature list with the code locations |
| [ARCHITECTURE](docs/ARCHITECTURE.md) | How the app is structured |
| [CONTRIBUTING](CONTRIBUTING.md) | Branches, tests and the design standard for contributors |
| [DESIGN](docs/DESIGN.md) | The binding design system for everything on screen |
| [RELEASE](docs/RELEASE.md) | Signing, releases and in-app updates |
| [SECURITY](docs/SECURITY.md) | Security notes and known open items |
| [CHANGELOG](CHANGELOG.md) | What changed in each version |

---

## Building

Requirements: Android Studio (current version) with the Android SDK. The Gradle wrapper downloads everything else.

```
git clone <this repository>
cd IPVIO-Stream
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

The APK is then in `app/build/outputs/apk/debug/`. For releases and in-app updates see [docs/RELEASE.md](docs/RELEASE.md). Every release must be signed with the same key (`keystore.properties`), otherwise users lose their data when updating.

Optional Google Drive sync and backup: [docs/GOOGLE_DRIVE.md](docs/GOOGLE_DRIVE.md).

Developers can optionally copy `secrets.properties.example` to `secrets.properties` (ignored by Git) and put their keys there. They are only used when no key was entered in the app.

Unit tests for the pure logic: `./gradlew test`. The test list and CI status are in [docs/TESTING.md](docs/TESTING.md).

## Project layout

```
app/src/main/java/com/ipvio/stream/   all Kotlin sources (one package)
  *Logic.kt                           pure, Android-free logic (covered by unit tests)
  Dict*.kt                            translations (one row per text: de¦en¦tr¦bs¦hr¦sr¦es¦fr¦it; the other languages are extra columns, see I18nCore.kt)
app/src/test/java/com/ipvio/stream/   JUnit tests
app/src/main/res/font/                Outfit and Inter (SIL Open Font License)
licenses/                             font licences
```

## Support the project

Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.

- Ko-fi: https://ko-fi.com/ipviodev
- PayPal: https://www.paypal.com/ncp/payment/EUSU4WAGRJNXY

IPVIO Stream stays free, ad-free and open source. Donations are voluntary and do not unlock any features.

## License

Copyright (C) 2026 IPVIO Stream contributors

IPVIO Stream is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License version 3** (see [LICENSE](LICENSE)). The GPL is required because the app includes the GPL-3.0 licensed FFmpeg audio decoder. See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) for the libraries, fonts and services used.

The name "IPVIO" and the IPVIO logo identify the original project. If you publish a modified version, please use your own name and logo so that users are not confused.

## Disclaimer

This software is provided "as is", without warranty of any kind. The authors do not provide, host, sell or link to any streams or playlists and are not responsible for how the app is used. Using playlists without the rights holders' permission may be illegal in your country.
