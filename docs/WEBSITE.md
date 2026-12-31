# Website: open changes

The website (https://emrodev.github.io/IPVIO-Stream/) holds the home page, the guides and the solutions for problems and error messages. The QR codes in the app open these pages, so an outdated page sends users the wrong way. It lives on the branch `gh-pages`; how to edit and build it is in the README there.

This file lists what the website still needs. Rule: `CLAUDE.md` section 20.

## When to add a row

Add a row in the same pull request when a change

- adds, removes or renames a function, a setting, a button or a menu path,
- changes how something is used (keys, phone page, setup),
- adds or changes an error message or an error code, or gives a problem a new solution,
- changes what is stored or sent (page `privacy`) or how the app is installed and updated.

A bug fix needs a row only when a page describes the old behaviour or a workaround. Internal changes need none.

## How a row is closed

1. The website shows the released version. Write the pages while the release is prepared, publish them together with the release.
2. Change the text in all ten languages (`_src/*.md`, home page in `_src/home.py` and `_src/lang/`), then run `python3 _src/build.py` there.
3. Never rename page names or error codes (`boomer-mode`, `403`): older app versions link to them.
4. A new error code in `HelpLinkLogic.kt` needs its answer on the website before the release.
5. Delete the row here when the change is online.

`.claude/scripts/pre-release-check.py` reports open rows as a warning.

## Open

| Task | Page | What to change |
|---|---|---|
| T-738 | `add-playlist`, `error-messages` | Stalker portals: new choice "Empty fields" ("Automatic" or "Send empty") for serial number and device IDs; try "Send empty" when the provider requires it or the portal rejects the login |
| T-680 | `add-playlist`, `channel-not-playing` | ClearKey channels of M3U lists play; Widevine and PlayReady do not; no download of such streams |
| T-493 | `boomer-mode`, home page | The name on screen is now "Simple Mode". Keep the page name in the address |
| T-493 | `autostart` | What to do when "Open setting" opens nothing: the app shows the way by hand, with the adb command |
| T-483, T-492 | `google-drive`, `backup-transfer`, `app-slow` | Check the paths that start with "Settings > Memory": backup and Google Drive have moved |
| T-492 | `update-fails`, home page | "Updates" and "Downloads" have their own tiles in Settings |
| T-492, T-503 | `posters-ratings`, `find-subtitles` | "API keys": keys are shown as text, a red X deletes one key |
| T-483 | `remote-keys`, `rewind-record` | The red key of a remote does not record; the round "Record" button does |
| T-506 | `remote-keys` | Colour keys can run player actions; they are assigned on the phone page |
| T-502 | `phone-setup`, `phone-page` | Type into input fields on the TV with the phone keyboard |
| T-382, T-506 | `phone-setup`, `find-subtitles` | Phone remote: "Now playing" card, audio and subtitle tracks, quick start, online subtitle search |
| T-507 | `categories-languages` | "Titles: …" sorts the posters, "Categories: …" sorts the names |
| T-527 | `rewind-record` | New setting "Rewind time" (30 minutes to 4 hours, default "By buffer size"); how much storage an hour needs; why it can be shorter; "Storage for the buffer" (USB stick or SD card); a long stay outside the app drops the buffer |
| T-527 | `rewind-record` | Live TV: the rewind bar in the player (Up to the bar, hold Left or Right, OK); tap or drag on a phone |
| T-508 | `channel-not-playing`, `error-messages` | 403 on every channel since 1.5.8 although the playlist loads: update the app (not proven for every provider, issue #478) |
| T-489 | `channel-not-playing`, `buffering` | New buttons "Try again", "Other source", "Back" and "Previous channel" in the final error message |
| T-488 | `titles-missing` | Stalker portals: the search page shows how far the title index is; everything can be searched already |
| T-494 | `add-playlist` | The page "Your playlist is ready" is gone; "Choose content" is in Settings |
| T-497 | `design-menu`, home page | Eight new ready-made designs, five new backgrounds |
| T-490 | home page | Sports Hub: several channels per game, channel search |
| T-276 | `profiles-parental`, `categories-languages`, home page | Kids hub, Anime hub and smart categories: check what is described |
| T-526 | `profiles-parental`, `privacy` | Trakt is connected per profile; an existing connection stays with the main profile. Deleting a profile removes all its data |
| T-530 | `categories-languages`, home page | A movie or series in several languages has "Play" and one "Language" button with a list of all languages; the playback options have no language choice; series: hold OK in the list to choose without playing (T-633) |
| T-533 | `categories-languages`, `playback` guides if they list the settings | New switch "Original language first" in Settings > Audio & subtitles |
| T-532 | `buffering` | With "Live TV: other quality on stutter" the player also switches after a 5 s hang or a failed start; up to 3 own fallback channels per channel (channel menu: "Choose fallback channel", then "Use as fallback for …" on the other channel) |
| T-531 | `categories-languages` | More languages are recognized from category names (Urdu, Bengali, Malayalam, Portuguese and others); check any list of languages |
| Redesign | home page, all guides with pictures | New screenshots in the new look |
| T-543 | `channel-not-playing`, `buffering` | A channel that does not start offers "Try again" after about 30 to 50 seconds; the app keeps trying behind it. Stalker portals: each retry asks for a new address |
| T-612 | `rewind-record`, `error-messages` | A broken-off recording shows its reason; a refused recording says which storage is too full; 4 GB limit on FAT32 sticks and cards |
| T-616 | pages that describe the reset buttons | They now cover all settings of the page or all settings pages |
| T-617 | pages that name "Memory" or a languages page | The tile is "Storage"; content languages are under Settings > Playlists > Content languages |
| T-618 | sports notifications | They need "Live results"; a competition must be switched on (except the own league of a favorite team) |
| T-619 | `phone-setup`, `phone-page` | A playlist can be deleted on the "Edit with phone" page |
| T-621 | `google-drive` | "Live sync" and the daily backup are separate switches; after the update switch the daily backup on again if it stopped |
| T-622 | `backup-transfer`, `privacy` | "Continue watching" is backed up and synced without stream addresses; older backup files still contain them |
| T-623 | `rewind-record` | The live buffer is released after 5 minutes in the background; recordings go on |
| T-624 | `google-drive` | A notification shows while a recording is copied; Android 15 limits the time for long copies |
| T-625 | `backup-transfer` | TV guide switches are backed up; the own guide address only in the encrypted Drive backup |
| T-632 | home page, `playback` guides about Live TV | New category "New" in Live TV: the channels the provider added in the last 7 days |
| T-637 | `categories-languages` | The button "This category" above the posters sorts one category only, "Like everywhere" undoes it; the title sort in the quick settings is the default |
| T-633 | `backup-transfer`, home page | Home without channels offers "Restore backup" and "Switch profile"; "Undo" after removing a title from "Continue watching" |
| T-636 | guide pages about Live TV and search | Live TV channel list: new button "Search channels" (also the last entry of the channel menu) searches inside the shown category, e.g. "4K UK"; Back or "Close" shows the full list again |
| T-631 | `categories-languages` or home page (maintainer picks) | New button on the series page: "Hide episode pictures" / "Show episode pictures", per series and profile |
| T-630 | guide pages about the TV guide / EPG | The TV guide without data now shows one panel with "Set up guide"; a missing EPG address is a warning in Settings > Live TV & guide |
| T-652 | a guide page about settings or categories (page names not checked) | New: "Clean up titles" hides prefixes such as "DE |" or "NF -" in front of names |
| T-656 | every guide page that names a path into Settings > General, Audio & subtitles, Live TV & guide, Playlists or API keys, and pages about trailers (page names not checked) | These pages now have tabs, so paths need the tab name; trailer switches: Settings > General > "Trailer"; without a TMDB key trailers work with Xtream providers that send a YouTube trailer |
| T-649 | guide pages about Live TV search (page names not checked) | "Search channels": filters "Categories only" and "Catch-up only" above the input field |
| T-648 | `add-playlist` and guide pages about sending from the phone (page names not checked) | After "Send to TV" the phone page stays and moves to the content choice by itself; no second scan |
| T-646 | guide pages about subtitles (page names not checked) | "Search subtitles online": the search term above the hits can be changed |
| T-655 | guide pages about the phone remote and API keys (page names not checked) | After scanning the QR code the phone asks once for the code on the TV (again after an app or TV restart); "API keys" on the phone remote opens the page on the TV as well, without asking for the code; the other phone pages show the same code as the remote while it runs |
| T-647 | guide pages about the Sports Hub (page names not checked) | More competitions from TheSportsDB and CFL (boxing, wrestling, MotoGP, darts, rugby and more), off until switched on; no live minute from TheSportsDB; abbreviations instead of crests for TheSportsDB (T-654) |
| T-628 | `add-playlist`, `channel-not-playing`, `backup-transfer` | A playlist can have its own identifier (User-Agent): "Advanced" when adding, or "Edit playlist"; for providers that accept only a certain one |
| T-642, T-643 | guide pages that tell about trailers (page names not checked) | Trailers are off for new installs; on Home a long OK on a title opens a menu with "Trailer" |
| T-478 | guide pages about downloads (page names not checked) | "Delete automatically" (14, 30 or 90 days) now really deletes finished downloads, also for a choice made before 1.6; downloads never played count from the first start after the update |
| T-079 | `add-playlist`, `channel-not-playing` (page names not checked) | A Stalker portal that blocks the MAC because the subscription ended now says "subscription expired <date>" in the error "The portal returned no channels (...)"; the fix is a renewal at the provider or another MAC |
| T-665 | pages that describe the lists of Movies and Series | On TV the "Grid" view shows the details of the highlighted title above the posters |
| T-667 | `phone-setup`, `phone-page`, `privacy`, and every page that names the code | The code on the TV has 6 digits, not 4 |
| T-674 | `channel-not-playing` and the error pages 429, 458, 509 and 407 (page names not checked) | New player message "Another device may be using the connection – retrying …"; a frozen picture restarts by itself |
| T-668 | `phone-setup`, `privacy`, and every page about backup and restore | A backup with playlists needs a password (at least 8 characters), typed on the TV; new button "Release playlists with a password" on the Wi-Fi tab; older versions do not restore the playlists from such a file |
| T-690 | `privacy`, and every page about live sync, backup and a second TV | Live sync has seven further switches under "Sync more areas" (playlists encrypted with the sync password); changes apply at the next start; buttons "Restart now" and "Undo last applied changes" |
| T-688 | `profiles` / parental control pages, `best-setup`, `privacy`, every page that suggests a child's profile with the Kids hub | New Kids profile: how to add it, the main PIN, what a child sees, no way out without the PIN (only clearing app data), "Always ask for the PIN at start", a TMDB key is needed |
| T-684 | pages about broken or hidden channels (`channel-not-playing`, page text not checked) | New switch "Retry broken channels" (Settings > Player, off by default): a Live TV channel marked as broken is tried again once a week and shows again when it answers; leave it off with a login that allows only one connection and several devices |
| T-686 | pages about series and player settings (page names not checked) | The next episode is preloaded near the end; new switch "Preload the next episode" under Settings > Player, on by default; not for portal (Stalker) playlists |
| T-672 | pages about movie and series playback and about sound problems | A short jump back needs no reload (not below 1.5 GB RAM); the player pauses when another app or a voice assistant takes the sound |
| T-676 | pages about changing channels and the player settings (page names not checked) | New setting "Keep last picture when changing channels" (on by default): no black picture between two channels |
| T-678 | pages about the TV guide (page text not checked) | A TV guide address may also deliver an XZ file (`.xml.xz`), besides `.gz` and plain XML |
| T-682 | pages that describe Live TV or its quick settings | New setting "Card style" with "Colored" and "Normal" for the channel cards of Live TV |
| T-735 | pages about VPN | New switch "Connect when the app starts" (Settings > General > DNS & VPN); toast "The VPN could not connect. See Settings > General > DNS & VPN." |
| T-736 | pages about VPN, problem solutions | New messages: "VPN disconnected" / "Traffic no longer goes through this VPN.", "The VPN server does not answer" / "The app has no internet at the moment.", "The VPN server name was not found"; buttons "Reconnect" and "Close". Solutions: another VPN app took over; server down or wrong |
| T-737 | pages about VPN, problem solutions | New switch "Kill switch" (this app only). New messages: "VPN not connected" / "The kill switch blocks the app's internet.", buttons "Reconnect" and "Continue without VPN". The VPN page text no longer says there is no kill switch. New line "This file does not send all of the app's traffic through the VPN...". Solutions: no video from a local server or proxy while blocked; no lists or pictures with the kill switch on; recordings and updates while the app is closed pause |
| T-731 | pages about adding a playlist and missing movies, series or channels | Missing titles: look at the line "... hidden by your choice" in Settings > Playlists, then "Choose content" > "Load everything"; up to 1.6 an old choice survived deleting the playlist. The country question starts with everything selected |
| T-730 | pages about adding a playlist and missing movies, series or channels | "The playlist arrived incomplete" now also comes when only part of the list arrived: reload later, close other devices on the same login; deleting and adding a playlist starts fresh |
| T-713 | pages about the Sports Hub, sources and playlists | New tab "Own servers" (Jellyfin, Tvheadend, network folder); switch "Football field" |
| T-712 | pages about Live TV categories, parental controls and privacy | New switch "Use open channel data" (off by default); with a PIN and hidden adult content it is switched off under Parental controls |
| T-711 | pages about the Sports Hub | New: playing field on the page of a running football game |
| T-710 | pages about recordings and storage | New: copy recordings to a WebDAV folder; no SMB |
| T-719 | pages about buffering, stutter and movies that stop | New switch "Larger read-ahead for movies (beta)" under Settings > Player > "Network and frame rate" (off by default; Android 8.1 and more than 3 GB of memory; not for Live TV) |
| T-714 | `remote-keys`, `design-menu`, pages about the Live TV player | Color key actions in groups, "Technical info (popup)" and "Technical info (stays on)"; "Button position"; eight more colour designs |
| T-720 | `remote-keys`, pages about the player menu, history and privacy | New: incognito mode (player menu, Settings > Storage > "History", color key) |
| T-721 | pages about profiles | New: "Choose picture" with twelve drawn pictures |
| T-717 | pages about the series page, settings and view | New: "Series page" with "Two columns", "Classic" and "TIVIM8" (TV) |
| T-724, T-725 | pages about the Live TV player, rewinding and the archive | New switch "Show “Recently watched”"; rewinding a channel with archive stays in the Live TV player with a timeline |
| T-726 | pages about the Kids profile and the main PIN | Friendlier wording about a forgotten PIN; the way back (clear the app data, restore a backup) is the same |
| T-715 | `remote-keys` | New: Settings > General > "Remote": own functions for held OK and arrows in the Live TV player, color keys, Info, Guide, Menu and learned keys; way back: hold Back for 5 seconds in the player; pressing a key twice quickly counts as holding it (T-722) |
| T-716 | pages about the Live TV player | New: "Arrange buttons" in the player menu and "Arrange in the live view" in the settings |
| T-709 | pages about sources and playlists | New: Jellyfin window under Settings > Playlists > "Own servers" (browse and play; no progress sync) |
| T-708 | pages about adding a playlist | Tvheadend: add the playlist address; the guide is found by itself. Password login is not supported |
| T-707 | pages about recordings | New: plan a recording by holding OK in the TV guide; list under Settings > Live TV; standby behaviour not verified |
| T-706 | pages about the player and background playback | New: Android picture-in-picture (menu entry and Home switch, off by default) |
| T-705 | pages about large playlists, hidden categories and first steps | New: "Tidy up the playlist" with undo |
| T-704 | pages about missing TV guide data and privacy | New: "Public TV guides" (off by default, up to 3 countries) |
| T-718 | pages about channel qualities and the channel menu | New switch "Qualities from all categories" (off by default): the channel menu lists the qualities of all categories |
| T-727 | pages about the player and series | New: "Still watching?" after three episodes without a key press; switch "Ask after three episodes" |
| T-728 | pages about wrong times in the TV guide | New: hold OK on a channel > "Time offset in the TV guide …" |
| T-729 | pages about subtitles | DVB subtitles with a wrong clock are corrected automatically on live channels |
| T-703 | pages about channel logos and privacy | New: "Add channel logos" (off by default) and "Own logo" in the channel menu |
| T-740 | pages about the look of the app | New: Settings > Design and color > "App icon", eight icons with TV banner; some devices show the change only after a restart, a pinned icon may have to be pinned again |
| T-739 | pages about Discover | Two large buttons "Like" and "Dislike" (before "More like this" and "Not interested") above "Play", "More info", "Trailer", "My list", "Next"; new screenshot |
| T-702 | pages about wrong times in the TV guide | The app corrects a time-zone shift of the provider's guide by itself; switch and "Detected correction" |
| T-701 | pages about reminders and the TV guide | New: "Automatic reminders"; holding OK on a programme > "Remind automatically …" |
| T-700 | pages about Live TV, the TV guide and event or pay-per-view channels | New switch "Event times from channel names" (off by default), the time zone choice and the category "Events by time" |

The list was started on 2026-12-23 from the CHANGELOG since 1.5.8. The page texts were searched for these topics, not read line by line. Only the English source was searched.
