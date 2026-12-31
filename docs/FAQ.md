# FAQ

Short answers. Labels in **bold** are the English labels in the app.

- How do I do something? See [HOW-TO.md](HOW-TO.md).
- What does this error mean? See [TROUBLESHOOTING.md](TROUBLESHOOTING.md).
- What can the app do? See [FUNCTIONS.md](FUNCTIONS.md).

Topics: [General](#general) · [Installing and updating](#installing-and-updating) · [Playlists](#playlists) · [Live TV and guide](#live-tv-and-guide) · [Recording and downloads](#recording-and-downloads) · [Movies, series and search](#movies-series-and-search) · [Posters and ratings](#posters-and-ratings) · [Sound and subtitles](#sound-and-subtitles) · [Phone](#phone) · [Children and privacy](#children-and-privacy) · [Backup and sync](#backup-and-sync) · [Look and speed](#look-and-speed) · [Help](#help)

## General

**Is IPVIO Stream free?**
Yes. It is free and open source (GPL-3.0). It is ad-free, and donations are voluntary and unlock nothing. The developer tries to keep everything free for himself too. Some features may therefore not come at all, if they would cost money to run (for example a paid service). That is a deliberate decision, not an oversight.

**Does the app include channels, films or series?**
No. It is only a player. You add your own legal playlist (Xtream Codes, M3U or Stalker portal).

**Is there a phone version?**
The app is designed for TV and the remote. On phones and tablets it runs in landscape: tap the video to show the controls, double-tap left or right to skip, double-tap in the middle to pause.

**Does it run on iPhone, Apple TV, Samsung or LG?**
No. It needs Android 7.0 or newer: Android TV, Google TV, Fire TV, boxes, phones and tablets.

**Does it run on every Fire TV?**
Not on models with Vega OS. They cannot install Android apps.

**Can you give me a playlist or recommend a provider?**
No. Please do not ask for this in the issues or on Reddit.

**Which languages does the app have?**
Sixteen. Change them under **Settings > Language & region**. Names of channels and movies come from your provider.

**Where can I ask questions or get news?**
On Reddit: [r/ipvio](https://www.reddit.com/r/ipvio). The source code and issues are on GitHub: [Emrodev/IPVIO-Stream](https://github.com/Emrodev/IPVIO-Stream).

**Why is the app GPL-3.0?**
It includes the Jellyfin FFmpeg audio decoder (GPL-3.0), which is needed for AC3/E-AC3/DTS sound. Derived works must stay open source under the same license.

**Can I use the name and logo?**
For your own modified version, please choose another name and logo.

## Installing and updating

**How do I install the APK on Fire TV / Android TV?**
Use the Downloader app with the code **4200542**, or enable "Install unknown apps" for a file manager and open the APK from the Releases page.

**Which Android version do I need?**
Android 7.0 (API 24) or newer.

**Will I lose my data when I update?**
No, as long as the new APK is signed with the same key as the installed one (see [RELEASE.md](RELEASE.md)). The app offers updates itself, from the GitHub release.

**How do I update?**
A window appears at the start when there is a new version. Or open **Settings > Updates > Check for updates now**.

**The update does not install and says the signature does not match.**
Install the APK from the official release. An APK signed by someone else cannot replace the installed app without removing your data.

**Google Play Protect says "harmful app blocked" when I install the APK.**
This was reported on two Xiaomi TV boxes (Android TV 9) with version 1.4.4 (issue #129). Play Protect gives no reason, and nothing in the app is known to trigger it. Before you install, check that the file is the official one: the SHA-256 digest of the signing certificate must match the one in the README section "Verify the APK" (`apksigner verify --print-certs IPVIO-Stream.apk`). If you trust the file, use the choice "Install anyway" in the Play Protect window when it is offered (under "More details"); on some boxes the window offers no such choice and the install fails (ADB: `INSTALL_FAILED_VERIFICATION_FAILURE`). Turning Play Protect off for the install is your own decision; turn it on again afterwards. The project cannot change how Play Protect rates an app. We have not found a fix yet.

## Playlists

**Which kinds of playlists work?**
M3U links and files, Xtream logins and Stalker portals.

**M3U or Xtream: which one is better?**
Xtream, if your provider offers it. You get descriptions and covers without a key, and you can load only chosen categories.

**My Xtream login works in other apps but not here (e.g. "error 884").**
Some providers block or limit `get.php`. The app then loads the account through `player_api.php` automatically.

**Can I use a Stalker portal (MAC address)?**
Yes: **Add playlist > Stalker portal**. Enter the portal address and the MAC address from your provider. Live channels and movies are loaded. Episodes load when you open a series. At first only the first page of each category is there; the search asks the portal for more.

**Can I use several playlists at the same time?**
Yes. Choose the playlist button at the top of **Movies** or **Series**, or **Playlist** in **Live TV**, and tick the ones you want. Each area has its own choice.

**What is the main list?**
The playlist the app works with first. Change it with **Edit > Make main list**.

**My playlist is very large and loads slowly.**
Load only your languages and categories: **Settings > Playlists > Choose content**. This helps more than anything else.

**How often is my playlist refreshed?**
Daily at 04:00 at first. Change it under **Settings > Playlists > Update automatically**. The update waits while you are watching.

**When does my subscription end?**
**Settings > Playlists** shows it if your provider sends the date. You can also enter a date with **Edit > End date** and get reminders.

**My provider changed the address. Do I lose my favorites?**
No. Change it with **Edit**. The new address is tested first, and your data moves with it.

**Where are my logins stored?**
Only on your device, encrypted if it has a secure key store. They are sent only to your provider.

## Live TV and guide

**How do I open the TV guide?**
Press Right while a channel is playing. You can also show it in the menu under **Settings > Menu**.

**How do I get back to the last channel?**
Press 0 or hold OK in the player.

**Up and Down are the wrong way round.**
Switch on **Settings > Live TV & guide > Up goes to the next channel**.

**Why does one channel show the wrong program?**
The names do not match. Hold OK on the channel and choose **Choose TV guide …**.

**All times are off by some hours.**
Set **Settings > Language & region > Time zone**.

**Why can I not watch past shows?**
Your provider must offer an archive for the channel. The app cannot add one.

**Why does the app need more than one connection?**
The home preview, the guide preview, a second picture and recording while you watch another channel each use one more. With a single connection switch off **Live preview on the home screen**.

**Can I always start with the same channel?**
Yes. Hold OK on it and choose **Set as start channel**.

## Recording and downloads

**Can I record live TV?**
Yes. Press OK in the player and choose the round **Record** button. The recording stops at the end of the show in the guide, plus 3 minutes. You find it under **Live TV > Recordings**.

**Does the red key of my remote record?**
No. The four color keys are free, and you assign them on the phone.

**Can I plan a recording for later?**
No. Set a reminder in the guide and start the recording when the show runs.

**Why is there no Record button?**
The channel uses HLS. Rewind and recording work only with normal live streams.

**Can I download movies and episodes?**
Yes, with **Download** on the page of the title. At least 2 GB must be free. Only download what you are allowed to use.

**Can I save to a USB stick?**
Yes. Recordings: **Settings > Live TV & guide > Storage for recordings**. Downloads: **Settings > Downloads > Download location**.

**What happens to my files when I uninstall the app?**
Recordings and downloads are deleted. They are not in the backup either.

## Movies, series and search

**What is the difference between Favorites and My list?**
**Favorites** are things you like and use often, also channels and categories. **My list** is for movies and series you want to watch later.

**How do I remove something from Continue watching?**
Hold OK on it.

**Why is a movie there several times?**
Your provider has it in several versions. The app joins what it can recognize. On the page of the title you choose source, quality and language.

**Why is a title marked with a warning sign?**
It failed when you played it. The mark goes away as soon as it plays again.

**Does the app check all links?**
No. Your provider would treat that as abuse.

**What is Discover?**
It asks for genre, mood and time and suggests up to five titles from your own playlist. It needs a TMDB key and learns only inside your profile.

**Can I search by voice?**
Yes, if the device has speech recognition. Otherwise use the microphone of your phone keyboard on the phone page.

## Posters and ratings

**Why are there no posters or ratings?**
Add your own free TMDB key (posters, descriptions, cast) and OMDb key (IMDb and Rotten Tomatoes) under **Settings > API keys**. Steps: [README](../README.md#your-own-api-keys-optional).

**Why does the app not come with a key?**
The code is public, so a shared key would be public too. Your own key is free.

**Where do descriptions and ratings come from without keys?**
With an Xtream login the app reads them from your provider. A plain M3U link has no such data.

**Does Trakt work?**
Yes, in one direction: the app reads your history and watchlist. It changes nothing in your Trakt account.

## Sound and subtitles

**There is no sound on one channel.**
Try another track under **Audio & subtitles**. Then set **Settings > Player > Source & quality > Sound output** to **Always decode in the app**.

**Live channels are quieter than other apps.**
Choose **Default** under **Settings > Audio & subtitles > Sound levelling**. It is off at first.

**Where do I get subtitles from?**
The player can search **SubDL** and **OpenSubtitles**. Each needs a free key from you: [SUBTITLES.md](SUBTITLES.md).

**Which subtitle service should I use?**
SubDL. OpenSubtitles has reduced its free API access, so a key may give only very few downloads per day.

**Can I see subtitles only for foreign languages?**
Yes: **Settings > Audio & subtitles > Subtitles > Only for foreign audio**.

## Phone

**Do I need an app on my phone?**
No. Scan the QR code on the TV; the phone opens a web page in its browser.

**What can I do on the phone?**
Steer the TV, type, search and start titles, add playlists, sort categories, enter keys and set the color keys. See [PHONE.md](PHONE.md).

**Can I use the phone keyboard for fields on the TV?**
Yes. Move the cursor to the field on the TV; the phone page then shows a text field for it. Not for PINs. Steps: [HOW-TO.md](HOW-TO.md#type-on-the-tv-with-the-phone-keyboard).

**The phone page does not open.**
Phone and TV must be on the same Wi-Fi. Turn off a VPN or a guest network on the phone.

**Is the phone connection safe?**
It needs the code from the TV and locks for one minute after 5 wrong codes. It is not encrypted, so do not use it on public Wi-Fi.

**Can I send the picture from the phone to the TV?**
No. The phone starts titles in the app on the TV.

## Children and privacy

**How do I protect children?**
Set a PIN under **Settings > Parental controls**, switch on **Hide adult content**, and give them their own profile. The filter looks for words in names and is not complete, so hide categories too.

**I forgot the PIN.**
Nobody can read or reset it. Make a backup, delete the data of the app in the TV settings and restore. A restore does not bring the parental PIN back.

**Can I hide what I watch?**
Hold OK on a category and choose **Make private**. Its titles leave no history.

**Does the app collect data?**
There is no account and no tracking. What goes to which service is in [PRIVACY.md](PRIVACY.md).

**What is in the QR codes for help?**
Topic, error code, language, app version and device model. Never your playlist, login or channel names.

## Backup and sync

**How do I move to a new TV?**
**Settings > Backup > Phone (Wi-Fi)** on both devices. No account needed. Steps: [HOW-TO.md](HOW-TO.md#move-to-a-new-tv).

**Can my favorites and history follow me to another device?**
Yes, with live sync over your own Google Drive: **Settings > Backup > Google Drive**. Switch it on for each device. Details: [GOOGLE_DRIVE.md](GOOGLE_DRIVE.md).

**Are my playlists and passwords in the backup?**
Only if you choose it. In Google Drive they are encrypted with your sync password. The file **Save backup with playlists …** contains them readable: do not share it.

**I forgot the sync password.**
The playlists in Drive are lost. Your favorites and history are not affected.

## Look and speed

**Why does the app look plain, without shadows and animations?**
Your device has little memory, so the app saves work. **Settings > General > Device performance > Strong device** brings everything back.

**Which settings help on a small stick?**
**Settings > General > Device performance > Weak device**, fewer languages, only one playlist at a time.

**The menu is cut off at the edge.**
**Settings > Design and color > Adjust screen edge**.

**Everything is too small.**
**Settings > Design and color > Display size**. Or set up **Simple Mode**: large tiles and nothing else.

**How do I leave Simple Mode?**
Choose **Exit Simple Mode** at the very bottom, or hold Back for 10 seconds. Forgot the PIN? Choose **Forgot the PIN?** and hold the button for 10 seconds.

**How do I go back to the start settings?**
**Reset this page** on a settings page, or **Settings > Reset all**. Playlists, favorites and history stay.

**Does the app work with a VPN?**
Yes, with a VPN app on the device or the WireGuard function under **Settings > General**. With "Kill switch" on, this app uses no internet while that VPN is not connected; other apps and the device are not covered.

## Help

**Something does not work.**
Look it up in [TROUBLESHOOTING.md](TROUBLESHOOTING.md), or open **Settings > Help** and scan the code.

**The app does not start after an update.**
Send the crash report (**Settings > Diagnostics > Open on phone**), or the logcat part that starts at "FATAL EXCEPTION", when you report it on Reddit or GitHub.

**How do I report a problem?**
See [Report a problem](TROUBLESHOOTING.md#5-report-a-problem).
