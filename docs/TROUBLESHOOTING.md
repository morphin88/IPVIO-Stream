# Troubleshooting

Find your problem or the message on the screen, then follow the steps from top to bottom. Stop when it works.

Labels in **bold** are the English labels in the app. `A > B` means: open A, then B. A number in a message is shown here as `n`.

**Shortcut in the app:** when something fails, the TV shows a QR code or a **Help** button. It opens the matching help on your phone.

## Contents

1. [Try this first](#1-try-this-first)
2. [Find your problem](#2-find-your-problem)
3. [Every message and what to do](#3-every-message-and-what-to-do)
4. [Who can fix it?](#4-who-can-fix-it)
5. [Report a problem](#5-report-a-problem)

---

## 1. Try this first

1. **Is it one channel or everything?** If other channels work, that channel is down at the provider.
2. **Does another app have internet?** If not, restart the router.
3. **Is another device using the same subscription?** Stop it and wait one minute.
4. **Has the subscription ended?** Look at **Settings > Playlists**.
5. **Is a VPN on?** Switch it off to test. If your provider needs one, switch it on.
6. **Refresh the playlist:** **Settings > Playlists > Reload**.
7. **Restart the TV:** unplug it for ten seconds.
8. **Install the latest version:** **Settings > Updates > Check for updates now**.

---

## 2. Find your problem

### Installing and starting

**The TV does not allow the installation**
Allow **Install unknown apps** for the app that opens the file (Downloader or a file manager). On Fire TV: Settings > My Fire TV > Developer options. If *Developer options* is missing, open *About* and press OK seven times on the device name.

**Play Protect blocks the app**
1. Make sure the file comes from the [releases page](https://github.com/Emrodev/IPVIO-Stream/releases/latest).
2. Open *More details* and choose *Install anyway*, if it is offered.
3. Some boxes do not offer this choice. There is no fix for them yet.

**The app does not start with the TV**
1. Open **Settings > General** and look below **Open when the device starts**.
2. If the permission is missing, choose **Open setting** and allow it. The app checks again when you come back.
3. No settings page opens? Choose **Instructions**: it shows the menu path and an `adb` command for a computer.
4. The app starts after a real start of the device, not when the TV only wakes from standby.
5. Some Fire TV models block autostart. The app cannot change that.

**The app crashes or closes**
1. Open **Settings > General > Device performance** and choose **Weak device**.
2. Load fewer languages: **Settings > Genres & categories > Content languages**.
3. Send the report ([section 5](#5-report-a-problem)). It holds the last crash.

### Playlist

**The playlist does not load**
Read the message and look it up in [section 3](#playlist-messages). Without a message:
1. Check for a typing error. Upper and lower case count.
2. Open the address on your phone. If it fails there too, it is the provider.
3. Large playlists take minutes. Choose fewer languages when the app offers it.

**Loading takes forever**
1. Choose **Choose languages** on the loading page and keep only yours.
2. For Xtream, switch on **Settings > Playlists > Download only the chosen categories**.
3. Use a network cable or move closer to the router.

**Channels, movies or series are missing**
1. **Settings > Genres & categories > Content languages:** is the language on?
2. **Ignore groups** and **Show and hide categories**, same page: is it hidden?
3. **Settings > Playlists > Choose content:** was it left out?
4. **Settings > Playlists > Edit:** are **Live TV**, **Movies** and **Series** on?
5. **Settings > Parental controls:** **Hide adult content** can hide titles by mistake.
6. **Settings > Player > Source & quality > Hide broken titles:** switch it off, or choose **Clear list**.
7. Press **Reload**, then **Reload playlist from scratch**.

**A Stalker portal shows only a few titles**
That is normal at first: the app loads only the first page of each category. Use the search. It also asks the portal.

**Every season is its own series**
Switch on **Settings > Playlists > Combine seasons** (Xtream only). The history of these series starts again.

**A second playlist does not appear**
Choose the playlist button at the top of **Movies** or **Series**, or **Playlist** in **Live TV**, and tick it. Each area has its own choice.

### Picture

**A channel does not start**
1. Try another channel.
2. Hold OK on the channel and choose another quality, if there is one.
3. Press **Reload** under **Settings > Playlists**. The address may be new.

**Movies work, live TV does not**
Often all connections are in use. Switch off **Settings > Player > Network and frame rate > Live preview on the home screen**. It uses a second connection.

**Sound, but a black picture**
1. Choose a lower quality: OK, then **Quality**.
2. Switch off **Settings > Player > Source & quality > Tunneled playback (Live TV)**.
3. Your device may not know the format. Try **Open externally** with VLC.

**The picture stutters or stops**
1. Try another channel and a lower quality.
2. Use a cable, or the 5 GHz Wi-Fi.
3. Set **Settings > Player > Network and frame rate > Buffer (for slow internet)** to **Large**.
4. Set **Automatic retries** to **More – keep trying longer**.
5. Live only: switch on **Settings > Player > Source & quality > Live TV: other quality on stutter**.
6. Only in the evening? Then the line or the provider is overloaded.

**The movement is not smooth, but nothing loads**
Set **Settings > Player > Network and frame rate > Match frame rate** to **Always (short black picture)**. This helps with 25 or 50 frames on a 60 Hz TV.

**The picture is cut off, stretched or has black bars**
- Player: **Settings > Aspect ratio**, then **Fit**. Black bars in **Fit** are part of the film.
- Menus cut off: **Settings > Design and color > Adjust screen edge**.

**The screensaver starts during a movie or in the menu**
Switch on **Settings > General > Keep the screen awake while browsing**. If the player says the screen cannot be kept on, raise the screensaver time in the TV settings.

### Sound

**No sound**
1. On the home page this is normal. The preview is always silent.
2. In the player: **Audio & subtitles**, then another track.
3. Is **Mute** on, for example by the phone remote or a color key?
4. Set **Settings > Audio & subtitles > Sound levelling** to **Off**.
5. Set **Settings > Player > Source & quality > Sound output** to **Always decode in the app**, then start the channel again. This helps with Dolby and DTS. You lose surround sound to a receiver.

**Too quiet, or voices are hard to understand**
**Settings > Audio & subtitles > Sound levelling > Clear speech**.

**Picture and sound do not match**
In the player: **Settings > Audio delay**. If only live TV is affected, switch off **Tunneled playback (Live TV)**.

**The wrong language starts**
Set **Settings > Audio & subtitles > Audio track**. If a title has several language versions, pick one on its page.

### Subtitles

**There are no subtitles**
1. In the player open **Audio & subtitles**. If it says the stream has none, use **Search subtitles online**.
2. The search needs a free key: [SUBTITLES.md](SUBTITLES.md).

**Subtitles appear although I do not want them**
Set **Settings > Audio & subtitles > Subtitles** to **Off** or **Only for foreign audio**.

**The search finds nothing**
1. Add a second language under **Second subtitle language**.
2. Switch off **Search only my subtitle languages**.

### TV guide, archive and recording

**The guide is empty**
1. Wait a few minutes after loading the playlist.
2. **Settings > Live TV & guide > Reload**.
3. Ask your provider for an XMLTV address, enter it there and choose **Save & load**.

**One channel shows no program or the wrong one**
Hold OK on the channel, choose **Choose TV guide …** and pick the right one. The name may differ.

**All times are wrong**
Set **Settings > Language & region > Time zone**. Many boxes are set to UTC.

**There is no archive**
Your provider decides. The page **Archive** and the archive icon in the guide show which channels have one. If your provider offers it but nothing is shown, press **Reload**.

**Rewind or Record is missing in the player**
1. The buttons do not appear for HLS streams.
2. Rewind needs **Settings > Live TV & guide > Rewind live TV**.
3. Is the button hidden? Look at **Player buttons (Live TV)** on the same page.

**The recording is missing, short or stopped**
1. Keep the device on. Restarting ends the recording.
2. At least 300 MB must be free at the start.
3. Were you watching another channel? Then two connections are needed.
4. Shows that run late: raise **Extra time after the show ends**.

**A reminder did not come**
The device must be on. Allow notifications for the app. Some TVs show them only in their own list.

### Search, posters and Discover

**No posters, descriptions or cast**
1. Enter a TMDB key under **Settings > API keys** and choose **Save and check**.
2. Restart the app once.
3. Still missing for single titles? The name in the playlist is too different from the real title.

**Automatic genres do not appear**
They need a TMDB key and some minutes. Above 60,000 titles they stay off: load fewer languages.

**Discover shows nothing**
It needs a TMDB key and the genre data of your titles. Leave the app open for a while. Then choose **Show any length** or **Show all genres**.

**The microphone is missing in the search**
Your device has no speech recognition. Use the phone page and the microphone of the phone keyboard, or switch on **Settings > General > Device keyboard in search**.

### Phone page

**The phone page does not open**
1. Same Wi-Fi on both? No guest network and no mobile data.
2. Switch off a VPN on the phone.
3. The TV app must be open.
4. Some routers separate devices. Switch off "client isolation" or "AP isolation".
5. Type the address by hand, with `http://` and the number at the end.

**The code is wrong or the page is locked**
Read the code again from the TV: it changes. After 5 wrong codes wait one minute.

### Backup and sync

**I forgot the PIN**
The app cannot show or reset it. **Reset all** keeps it. The only way is to make a backup, delete the app data in the TV settings and restore. A restore does not bring the parental PIN back.

**I forgot the PIN of Simple Mode**
Choose **Exit Simple Mode**, then **Forgot the PIN?** and hold the button for 10 seconds.

**A download is gone**
Is **Delete automatically** on under **Settings > Downloads**? It removes downloads that were not played for the chosen time.

**I forgot the sync password**
The playlists in Drive cannot be opened any more. Set a new password on a TV that still works and back up again.

**Live sync does nothing**
1. It must be switched on **on every device**, with the same Google account.
2. Check the last sync time and the error under **Settings > Backup > Google Drive**.
3. Leave both apps open for two minutes.

**Something is wrong after a restore**
**Settings > Backup > Google Drive > Undo last restore**. This works for restores from Google Drive.

### The app is slow

1. **Settings > General > Device performance > Weak device**. The app shows a plain look without shadows and motion.
2. Load fewer languages and categories.
3. Show only one playlist.
4. Free storage: delete unused apps, clear **Settings > Memory > Cache**.
5. After an update leave the app open for a few minutes. It sorts the playlist once.

### Sports

**No games or tables**
1. Is **Live results** on under **Settings > Sports Hub**?
2. Is the league on under **Competitions**? Newer ones are off at first.
3. ESPN shows tennis, Formula 1, UFC, golf and cricket only for current events.

**The alert spoils the goal**
Raise **Delay** under **Settings > Sports Hub > Alerts**, or switch on **Hide results**.

**No channel or the wrong one for a game**
Open the game and choose **Assign channel**. ESPN has no streams: the app compares your guide and channel names.

---

## 3. Every message and what to do

### Playlist messages

| Message | Meaning | What to do |
|---|---|---|
| **Access denied (401 or 403)** | Login wrong, subscription ended or blocked | Check user name and password. Look at the end date. Test without VPN. Then ask the provider |
| **Playlist not found (404). Check the address.** | The address is wrong or old | Compare it letter by letter. Ask for a new one |
| **The provider is currently limiting connections (429, 458, 509)** | Too many devices or requests | Stop other devices, wait some minutes, try again |
| **The provider’s server refuses the connection (512). Usually the server address is outdated or blocked. Ask the provider for the current address.** | Old or blocked address | Ask for the current address. Try another [DNS server](HOW-TO.md#use-a-vpn-or-another-dns-server) |
| **The provider has a problem right now (500 to 599)** | Server fault | Wait. Only the provider can fix it |
| **Server not found. Check the address and internet connection.** | Name unknown | Check spelling and internet. Try another DNS server |
| **No connection to the server.** | Server off, or wrong port | Check the number after the colon. Try later |
| **Timeout: the server is not responding.** | Server or line too slow | Try again. Restart the router |
| **Connection interrupted. Please try again.** | The line broke | Try again, use a cable |
| **Loading was interrupted several times. Your details are saved – press “Add” to try again.** | The app ended while loading, often because memory ran out | Press **Add** and choose fewer languages |
| **The provider’s certificate does not match the server address. Ask the provider for a current address.** | Address does not fit the server | Ask for the right address. Check date and time of the TV |
| **Secure connection failed (certificate).** | Same area, or wrong date on the TV | Check date and time first |
| **Unencrypted connection?** | The secure connection failed; the app asks before it goes on without encryption | Choose **Cancel** if you are not sure. Others in the network could read your login |
| **Please enter a valid address (starting with http:// or https://).** | Beginning is missing | Add `http://` or `https://` |
| **Invalid address.** | Typing error | Check for spaces |
| **This is not a valid M3U file.** | Wrong file | Ask for the M3U file or the login |
| **The server did not return a valid playlist.** | The answer is a web page or an error text | Check login and end date. Try **Xtream-Login** instead of the link |
| **The server returned no data.** | Empty answer | Try later, ask the provider |
| **No channels found in the playlist.** | List is empty or everything was filtered | Load it without filter. Ask the provider |
| **The playlist arrived incomplete. Please try again later.** | Download was cut | Try again |
| **The download could not be resumed. Please try again.** | Same | Try again |
| **The provider did not deliver the channel list. The previous list is kept – please try again later.** (also for movies and series) | Provider answered only partly | Your old list stays. Reload later |
| **The provider’s interface does not respond as expected.** | No Xtream interface at this address | Check the server address. Try the M3U link |
| **The playlist is too large for this device’s memory.** | Not enough memory | Choose **Choose languages**, load only yours |
| **The selected content is too large for this device's memory. Please choose fewer languages.** | Same | Choose fewer |
| **Not enough memory for another playlist on this device.** | Several playlists are too much | Untick one, or load fewer languages |
| **Not enough free storage on the device. Please free up space (e.g. delete unused apps) and try again.** | Storage is full | Delete apps or downloads |
| **The playlist file is gone. Please upload it again.** | File was deleted | Send it again |
| **This address is already saved as a playlist.** | Exists already | Use **Reload** or **Edit** |
| **A playlist is loading right now. Please try again in a moment.** | Busy | Wait |
| **The new address could not be loaded. The playlist stays unchanged.** | Edit failed | Nothing is lost. Check the new address |
| **Invalid backup server: enter an address like http://server.tld:8080.** | Wrong form | Server and port only, no login |
| **At least one content type must stay on.** | All three are off | Leave one on |
| **All languages of this playlist are hidden** | Filter hides everything | Choose **Show all languages** |
| **The saved login data could not be read. Please add the playlist again.** | Secure storage of the device was reset | Add the playlist again |
| **Loading failed (…)** with a file name | Unexpected fault in the app | Please [report it](#5-report-a-problem) with a photo |

### Stalker portal messages

| Message | What to do |
|---|---|
| **Portal address or MAC address is not valid.** | MAC looks like `00:1A:79:12:34:56`. The address often ends with `/c/` |
| **The portal rejected the login. Check the address and the MAC address.** | Compare both. Ask whether the MAC address is active. If your provider wants no serial number or device IDs, set "Empty fields" to "Send empty" |
| **The portal rejects this MAC address. Check MAC and subscription with your provider.** | Ask the provider to activate it |
| **The portal does not respond. Check the address.** | Check address and port, try later |
| **The portal returned no channels. Check the MAC address and subscription with your provider.** | Ask the provider. Some need the serial number and device IDs too |
| **The portal did not return a playback address. Try again later.** | Wait some minutes. If it stays, ask the provider |
| **Portal search not finished – try again in a minute** | The portal is slow. Search again |

### Player messages

| Message | Meaning | What to do |
|---|---|---|
| **Access denied (401 or 403)** | Login or subscription | See the playlist table |
| **This channel refuses access (403). It is often available only in some countries or only on the broadcaster's website.** | Your login is fine, this source is blocked | Try another channel |
| **This channel no longer exists at the provider.** / **This title no longer exists at the provider.** | Removed or moved | **Reload** the playlist |
| **Maximum connections of your provider reached. Stop another device or profile and try again.** | Too many streams | Stop other devices, wait a minute. Switch off the home preview |
| **The provider’s server refuses the connection (512). Usually the server address is outdated or blocked.** | Old or blocked address | Ask for the current address |
| **The provider has a problem right now (500 to 599)** | Server fault | Try later |
| **The provider refuses playback (n).** | Any other refusal | Try another channel, then ask the provider |
| **No connection to the provider. Check internet and network.** | Line or server is down | Test the internet, restart the router |
| **Connection lost – retrying (n)** | Short break | Wait. If it repeats: see *The picture stutters or stops* |
| **Stream ended – reconnecting …** | The provider ended the stream | Wait. If it repeats, the channel is overloaded |
| **Connection stuck – retrying** | Nothing arrives | Wait, then another channel |
| **This device cannot play this video format.** | Too much for the device | Lower quality, or **Open externally** |
| **The stream is faulty or not supported.** / **This stream format is not supported.** | Broken or unknown format | Another quality or channel |
| **Playback not possible.** | Other fault | Try again. If it stays, report it |
| **Stuttering – buffer will be larger next time** | The app learned from it | Start the title again |
| **Source broken** / **Source broken – playing another one** | One source failed | Nothing to do if another one plays |
| **This audio track cannot be played here – another track was selected** | Sound format unknown | Fine if you hear sound |
| **This device cannot play the sound of this channel (…)** | No track fits | Set **Sound output** to **Always decode in the app** |
| **No channel with this number** | Number not used | Press Left for the list |
| **The screen cannot be kept on – the screensaver may start.** | The device forbids it | Raise the screensaver time of the TV |
| **No external player installed (e.g. VLC)** | No other player | Install VLC |
| **Extra picture can’t be played** | Second stream failed | One connection only, or the device is too weak. Use SD channels |

### Archive, rewind and recording messages

| Message | What to do |
|---|---|
| **This program can't be played from the provider's archive. Back = live channel.** | The provider does not have it (any more). Try another show |
| **Not available in the archive** | Same |
| **No past programs in the guide.** | The guide has no past data for this channel |
| **Not enough free storage for the live buffer** | Choose a smaller **Buffer size** or free storage |
| **Not enough free storage** | At least 300 MB are needed for a recording |
| **Recording continues – this needs 2 simultaneous connections from your provider** | A note. If the picture stops, stay on the recorded channel |

### Download messages

| Message | What to do |
|---|---|
| **Not enough free storage for a download.** | At least 2 GB must be free. Use a USB stick or SD card |
| **This stream cannot be downloaded.** | The provider's format does not allow it |
| **Failed** | Choose **Retry**. Check whether the title still plays |
| **Waiting** | Often **Download only on Wi-Fi** is on and there is no Wi-Fi |
| **Stop playback before moving the downloads.** | Close the player first |
| **Pause or wait for the running downloads before moving them.** | Pause them |
| **Not enough free space at the new place.** | Free space there |
| **Moving failed. The downloads stay at the old place.** | Nothing is lost. Check the stick |

### Key and subtitle messages

| Message | What to do |
|---|---|
| **Key invalid** | Copy it again without spaces. OMDb: click the link in the e-mail first |
| **No key for the subtitle search. Settings > API keys** | Enter a SubDL or OpenSubtitles key |
| **No subtitles in the requested languages** | Add another language |
| **Daily limit reached** / **Too many requests, please try again later** | Wait until tomorrow or use the other service |
| **Subtitle could not be loaded** | Pick another file |
| **Secure connection failed. Check the device’s date and time** | Set date and time of the TV to automatic |
| **Server not found (DNS)** | Check internet and your own DNS server |
| **This device cannot store the key securely. It was not saved.** | The device has no secure storage. Nothing can be done in the app |

### Google Drive and backup messages

| Message | What to do |
|---|---|
| **The code has expired. Please connect again.** | Start again and confirm the code faster |
| **The sign-in was declined on the phone.** | Connect again and choose *Allow* |
| **Not connected to Google. Please connect again.** | Connect again. Your backups stay |
| **No connection to Google. Please check the internet.** | Check internet, VPN and DNS |
| **Google Drive reports an error.** | Try later. Is your Drive full? |
| **The sync password needs at least 8 characters.** | Choose a longer one |
| **Wrong sync password. Nothing was changed.** | Use the password of the device that made the backup |
| **This backup is not valid.** / **No valid backup found.** | Choose another file. It must be the JSON file of the app |
| **The safety copy could not be made. Nothing was changed.** | Free storage, then try again |
| **This backup no longer exists in Google Drive.** | Choose another one |
| **Backup failed.** | Free storage or another place |
| **This backup has no playlists. After the restart add your playlist again.** | Normal: playlists were not included |
| **This device has no file picker. Use Google Drive or the Wi-Fi transfer.** | Use one of these two |

### Phone and network messages

| Message | What to do |
|---|---|
| **The device is not connected to Wi-Fi.** | Connect the TV to the home network |
| **The server could not be started.** | Restart the app. Another app may use the ports 8765 to 8775 |
| **Wrong code. Go back and try again.** | Read the code again from the TV |
| **Too many attempts. Restart on the TV.** | Close the QR page on the TV, wait a minute, open it again |
| **Input incomplete or invalid.** | Fill in all fields |
| **The app is not open on the TV.** / **Error. Is the TV still on?** | Open the app on the TV |
| **The VPN permission was not granted.** | Connect again and allow the VPN question of Android |
| **The WireGuard configuration is invalid.** | Download the `.conf` file again. OpenVPN files do not work |
| **Connection failed** (VPN) | Test another server of your VPN provider |
| **No answer from …** (DNS test) | Choose another DNS server. Until then the app uses the DNS of the device |

### Trakt and MDBList messages

| Message | What to do |
|---|---|
| **Load a playlist first, then sync.** | Titles are matched with your playlist, so it must be loaded |
| **Trakt refused the sign-in. Please connect again.** | Choose **Connect Trakt** again |
| **Trakt cannot be reached right now. Try again later.** | Try later |
| **This is not an MDBList list address.** | Use the address of a public list or its number |
| **The list was not found.** | The list is private or deleted |
| **At most 10 lists.** | Remove one first |

### Update messages

| Message | What to do |
|---|---|
| **Allow the app “Install apps” once, then try again.** | Allow it for IPVIO Stream in the TV settings |
| **Download incomplete. Try again.** / **Update file incomplete** | Check free storage and try again |
| **Checksum mismatch. The file is damaged or has been changed. Try again.** | Try again. If it repeats, install with the Downloader code **4200542** |
| **The signature does not match the installed app.** | Your version is from another source. Back up **with** playlists, uninstall, install the official version, restore |
| **The installer could not be opened. Install the update by hand (see the FAQ on GitHub).** | Use the Downloader code **4200542**. Install over the old app, do not uninstall |
| **No connection. Check the network and try again.** | Check whether github.com opens |

### Sports messages

| Message | What to do |
|---|---|
| **The results service is not responding right now.** | Try later. Channels keep working |
| **Live results are off** | Choose **Turn on** |
| **No matching channel in your playlist** | Choose **Assign channel** |
| **No channel with archive** | Finished games need a channel with an archive |

---

## 4. Who can fix it?

| Problem | Who |
|---|---|
| 401, 403, 404, 458, 512, 500 to 599 | Your provider |
| One channel is down, no archive, no guide data | Your provider |
| Timeout, server not found | Your internet, or the provider |
| Stutter on every app | Your internet or the device |
| Crash, wrong display, **Loading failed (…)** with a file name | The app: please report it |

We do not sell channels and cannot help with subscriptions.

---

## 5. Report a problem

1. Open **Settings > Diagnostics > Open on phone**. Scan the code and open the page with the last crash report.
2. Copy the text. It contains no addresses, user names or passwords, but the name of your playlist. Change that line if you want.
3. Open an issue on [GitHub](https://github.com/Emrodev/IPVIO-Stream/issues/new/choose), where a form asks for everything we need, or post on [Reddit](https://www.reddit.com/r/ipvio).
4. Add: device, app version, what you did, what happened, and whether it happens every time.

Do not post your playlist address, login or a photo that shows them.
