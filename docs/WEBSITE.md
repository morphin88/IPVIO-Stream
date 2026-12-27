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

The list was started on 2026-12-23 from the CHANGELOG since 1.5.8. The page texts were searched for these topics, not read line by line. Only the English source was searched.
