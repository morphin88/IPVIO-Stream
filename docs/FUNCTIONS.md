# All functions

What the app can do, where you find it, what is set at first, and what it needs. Checked against the code of December 2026 with the redesign (after version 1.5.8).

- Labels in **bold** are the English labels in the app. `A > B` means: open A, then B.
- Step-by-step guides: [HOW-TO.md](HOW-TO.md). Problems: [TROUBLESHOOTING.md](TROUBLESHOOTING.md).
- For developers: [FEATURES.md](FEATURES.md) lists the code files and what was tested on devices.

"Checked against the code" means that the function is there and reachable. It does not mean that every function was tested on every device.

## Menu

| Entry | What it shows | At first |
|---|---|---|
| **Home** | Big picture, rows with your titles | shown, cannot be hidden |
| **Live TV** | Channels, lists, recordings, multi view | shown |
| **Movies**, **Series** | Rows, categories, all titles with filters | shown |
| **Anime** | Only the anime titles of your playlist | off, see **Smart categories** |
| **Sports** | Sports Hub with scores and tables | shown |
| **EPG** | TV guide as an own page | hidden |
| **Favorites** | Favorite channels, movies, series | shown |
| **My list** | Titles saved for later | shown |
| **History** | Watched movies and series | shown |
| **Search** | Same as the search at the top | hidden |
| **Downloads** | Saved titles and their progress | shown |
| **Archive** | Past shows of channels with an archive | hidden |
| **Discover** | Suggestions by mood and time | on for existing users with a TMDB key; new users are asked |
| **Settings** | All settings, with search | shown, cannot be hidden |
| **Phone search** | QR code for the phone remote | always at the bottom |

Order, visibility and position: **Settings > Menu**. At the top right: quick settings for the page, playlist button (from two playlists on), clock, bell with updates, reminders and new episodes, profile.

## Playlists

| Function | Where | At first | Needs or limits |
|---|---|---|---|
| M3U link or file | **Add playlist** | – | – |
| Xtream login | **Add playlist > Xtream-Login** | – | Gives descriptions and covers without a key |
| Stalker portal | **Add playlist > Stalker portal** | – | MAC address. Loads page 1 of each category; the search asks the portal for more |
| Demo without playlist | **Continue without playlist** | – | Nothing is saved |
| Choose languages and categories before loading | **Settings > Playlists > Choose content before loading** | on | – |
| Download only the chosen categories | **Settings > Playlists** | off | Xtream only |
| Choose again later | **Settings > Playlists > Choose content** | – | – |
| Several playlists at once, per area | Playlist button in **Movies**, **Series**, **Live TV** | main list | Memory for each playlist |
| Switch off live TV, movies or series | **Settings > Playlists > Edit** | all on | At least one stays on |
| Backup servers | **Settings > Playlists > Edit > + Backup server** | none | Xtream |
| Change the address and keep everything | **Settings > Playlists > Edit** | – | The new address is tested first |
| Combine seasons | **Settings > Playlists > Combine seasons** | off | Xtream. History of these series starts again |
| Automatic update | **Settings > Playlists > Update automatically** | daily, 04:00 | Waits while something plays |
| Own update plan per playlist | **Settings > Playlists > Edit** | general plan | – |
| End date with reminder | **Settings > Playlists > Edit > End date** | from the provider | 7 days, 1 day and the day before |
| Load from scratch | **Settings > Playlists > Reload playlist from scratch** | – | Keeps name, servers and languages |
| Edit on the phone | **Settings > Playlists > Edit with phone** | – | Same Wi-Fi |

## Live TV

| Function | Where | At first | Needs or limits |
|---|---|---|---|
| Channel list and categories in the player | Left | – | – |
| TV guide in the player | Right | – | Guide data |
| Channel number | Number keys, up to 4 digits | – | – |
| Last channel | 0 or hold OK in the player | – | – |
| Up goes to the next channel | **Settings > Live TV & guide** | off | – |
| Genre categories in Live TV | **Settings > Live TV & guide** | on | – |
| One row for all qualities of a channel | **Settings > Live TV & guide > Bundle channel qualities** | on | Same channel name |
| Qualities from other categories in the channel menu | **Settings > Live TV & guide > Qualities from all categories** | off | Needs "Bundle channel qualities" |
| Favorites, own lists, sorting | Hold OK | – | – |
| Start channel | Hold OK > **Set as start channel** | none | – |
| Preview in the TV guide | **Settings > Live TV & guide** | off | Second connection |
| Guide zoom, row height, past programs, preview | **Quick settings** in the guide | – | – |
| Guide search | **Search the TV guide** | – | – |
| Own XMLTV guide | **Settings > Live TV & guide** | none | Several addresses, separated by spaces |
| Guide for one channel by hand | Hold OK > **Choose TV guide …** | automatic | – |
| Guide times of one channel are off | Hold OK > **Time offset in the TV guide …** | none | -180 to +180 minutes |
| Reminders | OK on a later show | 5 minutes before | Device must be on |
| Archive (catch-up) | Guide, player or menu | – | Provider must offer it |
| Rewind live TV | **Settings > Live TV & guide** | off | Not for HLS. 256 MB to 2 GB |
| Recording | **Record** button in the player | 3 min extra time | Not for HLS. 300 MB free. 4 hours without guide data |
| Copy recordings to Google Drive | **Settings > Live TV & guide** | off | Drive connected, Wi-Fi or LAN |
| Player buttons (Live TV) | **Settings > Live TV & guide** | 7 buttons, left | Position: left, center, right |
| Size of the channel rows | **Settings > Live TV & guide** | **Small** | – |
| Second picture | Player **Settings > Extra picture** | off | Second connection, strong device |
| Multi view with 2 to 4 tiles | **Live TV > Multi view** | – | One connection per tile |

## Movies and series

| Function | Where | At first | Needs or limits |
|---|---|---|---|
| Resume, from the start, continue with the next episode | Page of the title | – | – |
| Sort and filter by rating, year, category, genre, country, language, source | All titles | – | Some filters need TMDB data |
| Grid or cinema view, titles per row | Quick settings of the list, **Settings > View** | – | – |
| Choose source, quality, language | **Playback options** on the page | automatic | More than one version |
| Always show playback options | **Settings > Audio & subtitles** | off | – |
| Technical info on the page | **Settings > Player > Source & quality** | on | Short connection to the provider |
| Watched marks for movie, episode, season, series | **Watched** or hold OK | – | – |
| Jump to episode | Long series | – | – |
| Cast, director, their titles in your playlist | Page of the title | – | TMDB key |
| Trailer in the app or on YouTube | **Trailer** | – | TMDB or provider data |
| Trailers start by themselves | **Settings > General** | on | TMDB key, not on phones |
| Similar titles | Bottom of the page | – | TMDB key |
| New episodes notice | Bell | – | – |
| Downloads: movie, episode, season | **Download** | – | 2 GB free |
| Download place, only on Wi-Fi, delete automatically | **Settings > Downloads**, also **Settings** on the Downloads page | device, off, off | – |
| External player | **External** | – | For example VLC |
| Continue watching on the TV home screen | **Settings > General** | off | Android TV or Google TV 8 or newer |
| Recommendations on the TV home screen | **Settings > General** | off | Discover and a TMDB key |

## Player

| Function | Where | At first |
|---|---|---|
| Skip length | **Settings > Player > Playback** | 10 s |
| Hide control bar | same page | 4 s |
| Picture shape | same page, or in the player | **Fit** |
| Jump to 0 to 90 % | Number keys (movies) | – |
| Offer to skip intro / skip automatically | **Settings > Player > Intro and next episode** | on / off |
| Next episode automatically | same page | on |
| "Still watching?" after three episodes without a key press | same page > **Ask after three episodes** | on |
| Skip credits automatically | same page | off |
| Clock and end time on the picture | **Settings > Player > Clock on screen** | off |
| Buffer | **Settings > Player > Network and frame rate** | **Automatic** |
| Automatic retries | same page | **Normal**: movies 3, live 50 |
| Match frame rate | same page | **Only seamless** |
| Live preview on the home screen | same page | on |
| Quality with several sources | **Settings > Player > Source & quality** | **Automatic (suits this device)** |
| Switch automatically on problems | same page | on |
| Live TV: other quality on stutter | same page | off |
| Tunneled playback | same page | off |
| Sound output | same page | **Automatic** |
| Hide broken titles | same page, **Broken links** | off, only a warning sign |
| Speed 0.5x to 2x, sleep timer 15 to 120 min, technical info | Player **Settings** | off |

## Sound and subtitles

| Function | Where | At first | Needs or limits |
|---|---|---|---|
| First and second audio language | **Settings > Audio & subtitles** | app language | – |
| Subtitles off, always, only for foreign audio | same page | off | – |
| Up to three subtitle languages | same page | app language | – |
| Subtitles for the hard of hearing | same page | off | Stream must have them |
| Subtitle style | same page or player | – | Not for picture subtitles |
| Subtitle search online | Player > **Audio & subtitles** | – | SubDL or OpenSubtitles key |
| Subtitle delay | Player **Settings** | 0 | For this title |
| Audio delay | Player **Settings** | 0 | For all titles |
| Sound levelling | **Settings > Audio & subtitles** | off | Not for sound passed on to a receiver |

## Search and suggestions

| Function | Where | Needs or limits |
|---|---|---|
| Search in movies, series, channels, sports, people | Top of the screen | People need a TMDB key |
| Voice search | Microphone in the search | Speech recognition on the device |
| Search from the phone | **Phone search** | Same Wi-Fi |
| Discover | Menu | TMDB key. Up to 5 titles per round, only from your playlist |
| Top 10 today | Home page row | TMDB key. Only titles you have |
| Surprise me | Color key | – |

## Sports Hub

Scores, schedules, tables, teams and players come from ESPN, an unofficial source. The app adds the channels from your playlist.

| Function | Where | At first |
|---|---|---|
| Live results | **Settings > Sports Hub** | on |
| Choose sports and competitions | same page | main leagues on, newer ones off |
| Favorite teams, competitions, players, sports | **Sports > Favorites** | none |
| Alerts at kick-off and goals | **Settings > Sports Hub > Alerts** | on, 30 s delay |
| OK on an alert opens the channel | same page | on |
| Reminder for single games | Menu key on a game | – |
| Score overlay over any program | Page of the game | off |
| Match Center: events, statistics, lineups, head to head | OK or hold OK on a game | – |
| Assign a channel to a game | Page of the game | automatic |
| Hide results | **Settings > Sports Hub** | off |
| Finished games from the archive | **Sports > Archive** | – |
| Order, show or hide tabs and sections, first tab, size | **Customize Sports Hub** | **Overview** first |

## Organize and protect

| Function | Where | At first | Needs or limits |
|---|---|---|---|
| Content languages, ignore groups, hide categories | **Settings > Genres & categories** | all shown | – |
| Automatic genres | same page | off | TMDB key, up to 60,000 titles |
| Smart categories (for example heists, time travel) | same page | off | TMDB key. The app asks before loading |
| Anime hub | same page | off | TMDB key. Own menu entry |
| Sort categories, favorite categories | Hold OK on a category | provider order | – |
| Private categories | Hold OK > **Make private** | none | No history |
| Profiles | **Settings > Profiles** | 1, question at the start | Up to 5, each with an optional PIN |
| Profile picture | **Settings > Profiles > Choose picture** | first letter | Twelve drawn pictures |
| Layout of the series page (TV) | **Settings > View > Series page** | Two columns | Also "Classic" and "TIVIM8" |
| Incognito mode | **Settings > Storage > History**, player menu, color key | off | Nothing watched or searched is remembered; ends with the app |
| Parental controls | **Settings > Parental controls** | off | 4-digit PIN. 5 wrong tries lock for 60 s |
| Never show adult content on the home pages | same page | on | – |
| Simple Mode | **Settings > Simple Mode** | off | Leave with **Exit Simple Mode** or Back for 10 s. PIN optional |

## Lists and ratings from other services

| Service | What it gives | Key or account |
|---|---|---|
| TMDB | Posters, descriptions, cast, trailers, genres | free key |
| OMDb | IMDb and Rotten Tomatoes ratings | free key |
| MDBList | More ratings, up to 10 lists as categories | free key, not in backups |
| Trakt | Watched marks, history, watchlist. The app only reads | account |
| Letterboxd, MyAnimeList | Import of an export file | file |
| TheIntroDB | Times of intros and credits | none |
| SubDL, OpenSubtitles | Subtitles | free key |

Everything is optional. Without keys the app shows what your provider sends.

## Look

| Function | Where | At first |
|---|---|---|
| Seven styles, for example **Minimal**, **Compact**, **Soft** | **Settings > Design and color > Style** | IPVIO |
| Look of the selected element | **Settings > Design and color > Focus** | **White** |
| Color theme, own colors, background | **Settings > Design and color** | – |
| Animations | same page | **Normal** |
| Font, font size | same page | Outfit, normal |
| Display size | same page | 85 % |
| Adjust screen edge | same page | none |
| Grid or cinema, titles per row, sorting, category view | **Settings > View** | **Grid** |
| Menu: position, text, order | **Settings > Menu** | left, icons only |
| Start page style, card size, pictures, rows and widgets | **Settings > Customize home** | **Big preview**, **Normal**, **Cover** |
| Quick settings of a page | Last button of the header | – |
| Languages of the app (16, Arabic and Hebrew from right to left) | **Settings > Language & region** | device |

## Start and system

| Function | Where | At first | Needs or limits |
|---|---|---|---|
| Open when the device starts | **Settings > General** | off | Permission; blocked on some Fire TVs |
| Start page | same page | **Home** | – |
| Play last channel on start, resume last title | same page | off | – |
| Confirm exit | same page | on | – |
| Keep the screen awake while browsing | same page | on | – |
| Device performance | same page | **Automatic** | Plain look by itself on devices with about 1.5 GB memory or less |
| DNS server | same page | **System default** | Not for the video stream |
| VPN (WireGuard) | same page | none | `.conf` file. Switches "Connect when the app starts" and "Kill switch" (this app only), both off by default. Not verified on all devices |
| Color keys | Phone page > **Setup > Color keys**, or Settings > General > **Remote** | free | 8 actions: press and hold |
| Keys of the TV remote | Settings > General > **Remote** | free | press and hold per key, "Add key" for others |
| Arrange player buttons | Live TV player > Settings > **Arrange buttons** | free | also Settings > Live TV & guide |
| Update check | **Settings > Updates** | once a day | – |
| Diagnostics and report | **Settings > Diagnostics** | – | Contains no logins |
| Help by QR code | **Settings > Help**, and at errors | – | Phone with internet |

## Phone, backup and sync

| Function | Where | Needs or limits |
|---|---|---|
| Remote, keyboard, search, categories, playlists, keys on the phone | **Phone search** | Same Wi-Fi, code from the TV |
| Backup to a file | **Settings > Backup > File** | File picker on the device |
| Transfer to another device | **Settings > Backup > Phone (Wi-Fi)** | Same Wi-Fi |
| Google Drive backup by hand or daily | **Settings > Backup > Google Drive** | Google account |
| Live sync of favorites and history | same page | On for each device |
| Playlists and keys encrypted in Drive | same page | Sync password, 8 characters or more |
| Undo last restore | same page | Restores from Drive |

The parental PIN never leaves the device: no backup contains it, and a restore does not change it. Backup files made with version 1.5.8 or older contain a check value from which the PIN can be found, so do not share them.

## What the app does not do

- It contains no channels, movies or playlists, and gives no links.
- No iPhone, Apple TV, Samsung or LG version. It needs Android 7.0 or newer.
- No casting from the phone to the TV. The phone controls the TV app.
- No planned recording: a recording is started while the show runs.
- No downloads of live channels. Use a recording.
