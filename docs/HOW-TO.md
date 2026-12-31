# How-to: IPVIO Stream step by step

Every task has its own short guide. Labels in **bold** are the English labels in the app. `A > B` means: open A, then B.

- Looking for one function? See [FUNCTIONS.md](FUNCTIONS.md).
- Something does not work? See [TROUBLESHOOTING.md](TROUBLESHOOTING.md).
- A quick question? See [FAQ.md](FAQ.md).

**Two tricks that help everywhere**

1. **Hold OK** (about half a second) on a channel, category or title. A menu with more actions opens. A menu button on the remote does the same.
2. **Settings** has a search field at the top. Type a word such as "subtitle" and open the hit.

## Contents

| Start | Watch | Live TV | Organize | Set up | Devices |
|---|---|---|---|---|---|
| [Install](#install-the-app) | [Find a title](#find-something-to-watch) | [Zap](#switch-channels) | [Favorites](#add-favorites) | [API keys](#add-posters-and-ratings) | [Phone remote](#use-the-phone-as-remote-and-keyboard) |
| [Add a playlist](#add-a-playlist) | [Resume](#continue-where-you-stopped) | [TV guide](#use-the-tv-guide) | [My list](#save-titles-for-later) | [Look](#change-the-look) | [Backup](#make-a-backup) |
| [First 5 minutes](#the-first-five-minutes) | [Sound and subtitles](#change-sound-and-subtitles) | [Archive](#watch-a-show-you-missed) | [Channel lists](#make-your-own-channel-lists) | [Home page](#build-your-own-home-page) | [New TV](#move-to-a-new-tv) |
| [Update](#update-the-app) | [Downloads](#download-movies-and-episodes) | [Record](#record-a-show) | [Hide things](#hide-languages-and-categories) | [Profiles and PIN](#set-up-profiles-and-a-pin) | [Several TVs](#keep-several-tvs-in-sync) |
| | [Discover](#let-discover-suggest-something) | [Two pictures](#watch-two-to-four-channels) | [Own lists online](#bring-lists-from-trakt-letterboxd-or-myanimelist) | [Simple Mode](#set-up-simple-mode) | [VPN and DNS](#use-a-vpn-or-another-dns-server) |

---

## Start

### Install the app
1. Install **Downloader** from the app store of your TV.
2. Enter the code **4200542**. The app file downloads.
3. Allow **Install unknown apps** for Downloader when the TV asks.
4. Choose **Install**, then **Open**.

You need Android 7.0 or newer. Fire TV models with Vega OS cannot install Android apps.

### Add a playlist
The app contains no channels. You get the login from your provider.

1. On the first start the **Add playlist** page opens. Later: **Settings > Playlists > + Add another playlist**.
2. Choose **Enter it here** and pick what your provider gave you:

| You have | Choose | Enter |
|---|---|---|
| One web address | **M3U link** | The full address with `http://` or `https://` |
| Server, user name, password | **Xtream-Login** | All three, exactly as sent |
| Portal and MAC address | **Stalker portal** | Portal address and MAC address |
| A file | **File from device** | Pick the file, or send it from the phone |

3. Press **Add**.
4. Choose your languages and categories, then **Download**. Pick only what you watch: loading is faster and needs less memory.

Typing is easier on the phone: choose **Enter it on your phone** and scan the QR code.

Just want to look around? Choose **Continue without playlist**. A demo opens. Nothing is saved.

### The first five minutes
1. Check **Settings > Language & region**: language, time format, time zone.
2. Hold OK on your favorite channels and choose **Add to favorites**.
3. Add a free TMDB key for posters: [Add posters and ratings](#add-posters-and-ratings).
4. A small stick? The app chooses a plain look by itself when there is little memory. Still slow? Set **Settings > General > Device performance** to **Weak device**.
5. Make a [backup](#make-a-backup).

### Update the app
1. When a new version exists, a window appears at the start and an entry in the bell at the top right.
2. Choose **Update now**. Or open **Settings > Updates > Check for updates now**.
3. Android asks once before it installs. Playlists, favorites and settings stay.

---

## Watch

### Find something to watch
- **Search:** open the search at the top. It covers movies, series, channels, sports and people. Small typos are fine.
- **By voice:** the microphone in the search appears when the device has speech recognition. Otherwise use the microphone of your phone keyboard on the [phone page](#use-the-phone-as-remote-and-keyboard).
- **By filter:** in **Movies** or **Series** open all titles and filter by **Rating**, **Year**, **Genre**, **Country**, **Language** or **Source**.
- **By person:** open a title, choose an actor or director. You see which of their titles are in your playlist. This needs a TMDB key.

### Continue where you stopped
- Started titles are in **Continue watching** on the home page.
- Open the title and choose **Resume** or **From start**.
- To remove an entry, hold OK on it.
- Want it on the start screen of your Google TV too? Switch on **Settings > General > Continue watching on the TV home screen**.

### Mark as watched
- **Movie:** open it and choose **Watched** or **Mark as watched**.
- **Episode:** hold OK on the episode.
- **Season or series:** open the series, then **Watched > Season watched** or **Series watched**.

### Jump inside a movie
| Key | What happens |
|---|---|
| Left / Right | Skip 10 seconds. Hold to go faster |
| 0 to 9 | Jump to 0 % to 90 % |
| OK while skipping | Play from the chosen spot |
| Back while skipping | Cancel the jump |

Change the step under **Settings > Player > Playback > Skip left/right**.

### Skip intros and credits
Open **Settings > Player > Intro and next episode**.
- **Offer to skip intro** shows a button (on at first).
- **Skip intro automatically** and **Skip credits automatically** do it without asking.

The times come from a community database and do not exist for every series.

### Change sound and subtitles
1. While playing press OK and choose **Audio & subtitles**.
2. Pick the audio track on the left. Press Right for the subtitles.
3. The app remembers your choice for this movie or series.

Set your usual languages once under **Settings > Audio & subtitles**. Useful: set **Subtitles** to **Only for foreign audio**.

### Get subtitles from the internet
1. Create a free key at subdl.com and enter it under **Settings > API keys > SubDL API key**. Details: [SUBTITLES.md](SUBTITLES.md).
2. In the player open **Audio & subtitles > Search subtitles online**.
3. Pick one. It is attached at once, and again the next time you play the title.

Text too early or too late? Open **Settings** in the player, then **Subtitle delay**.

### Fix sound that runs before or after the picture
In the player open **Settings > Audio delay**. It applies to all titles on this device.

### Make quiet channels louder
Open **Settings > Audio & subtitles > Sound levelling**.
- **Default** raises quiet channels and evens out jumps.
- **Clear speech** brings voices forward.
- **Night mode** tames loud scenes.

### Choose the quality or another source
- **For one title:** open it and use **Playback options**: quality, source, language.
- **Always:** **Settings > Player > Source & quality > With several sources**.
- **While watching:** OK, then **Quality**.

### Use speed, sleep timer and picture shape
Open **Settings** in the player: **Playback speed** (0.5x to 2x), **Sleep timer** (15 to 120 minutes), **Aspect ratio** (**Fit**, **Crop**, **Stretch**, zoom), **Clock on screen**, **Technical info**.

### Play in another app
In the player open **Settings > Open externally**, or choose **External** on the page of the title. You need a player such as VLC.

### Download movies and episodes
1. Open the title and choose **Download**. For a series you then choose **Pick episodes** or **Pick season**.
2. Find the files in the menu under **Downloads**. They play without internet.
3. Choose the place under **Settings > Downloads > Download location**.

Set **Delete automatically** there if old downloads should go after 14, 30 or 90 days. At least 2 GB must be free. Live channels cannot be downloaded, use [recording](#record-a-show). Only download what you are allowed to use.

### Let Discover suggest something
1. Open **Discover** in the menu. You need a TMDB key.
2. Answer the questions: genre, mood, time, movie or series.
3. You get up to five titles from your own playlist. Choose **Play**, **More like this** or **Not interested**.

It learns from your answers, only in your profile. Change or switch it off under **Settings > Discover**.

---

## Live TV

### Switch channels
| Key | What happens |
|---|---|
| Up / Down | Previous or next channel |
| Left | Channel list, press Left again for the categories |
| Right | TV guide |
| Numbers | Go to that channel number |
| 0 or hold OK | Back to the last channel |
| OK | Show the controls |

Up and Down feel wrong? Switch on **Settings > Live TV & guide > Up goes to the next channel**.

### Use the TV guide
1. Press Right while a channel is playing, or open **TV guide** in **Live TV**.
2. Move with the arrow keys. OK on a running show plays it, OK on a later show offers **Set reminder**.
3. The menu button changes zoom, row height and past programs.

Search for a show with **Search the TV guide**. You want the guide in the menu? Show it under **Settings > Menu**.

### Set a reminder
1. In the TV guide press OK on a later show and choose **Set reminder**.
2. Shortly before the start a card with **Switch** appears. If the app is closed you get a notification.
3. Set the lead time (0 to 15 minutes) under **Settings > Live TV & guide > Remind me**.

### Watch a show you missed
This works only on channels with an archive. Your provider decides which ones and how many days.
- **Guide:** press OK on a past show, then **Watch from archive**.
- **Player:** **From the beginning** restarts the running show, **Archive** lists the missed ones.
- **Menu:** show the entry **Archive** under **Settings > Menu**.

Back returns to the live picture.

### Pause and rewind live TV
1. Switch on **Settings > Live TV & guide > Rewind live TV**.
2. Choose a **Buffer size**. 512 MB is about 10 to 20 minutes in HD.
3. Pause, jump back with the rewind keys, and catch up with **Back to live**.

It works with normal streams, not with HLS. The buffer is deleted when you close the player.

### Record a show
1. While the channel plays press OK and choose the round **Record** button on the screen.
2. The show is recorded until its end in the TV guide plus 3 minutes. Without guide data it stops after 4 hours.
3. Find it in **Live TV > Recordings**.

Choose a USB stick under **Settings > Live TV & guide > Storage for recordings**. The red key of the remote does not record; it is a free [color key](#use-the-color-keys).

### Watch two to four channels
- **Second picture:** in the player open **Settings > Extra picture** and pick a channel. Change **Layout**, **Sound from**, **Window size** and **Position** there.
- **Two to four tiles:** open **Live TV > Multi view**. OK gives a tile the sound, hold OK to change its channel.

Every picture needs its own connection at your provider. Weak devices should use SD channels.

### Follow sports
1. Open **Sports** in the menu. Scores come from ESPN.
2. Choose sports and leagues under **Settings > Sports Hub**.
3. Save teams under **Teams** or **Favorites**. Arrange the tabs with **Customize Sports Hub**. You get an alert at kick-off and on goals.
4. OK on the alert opens a channel that shows the game.

Wrong channel? Open the game and choose **Assign channel**. Do you watch with a delay? Raise **Delay**, or switch on **Hide results**.

---

## Organize

### Add favorites
- **Channel or category:** hold OK, then **Add to favorites**.
- **Movie or series:** open it and choose **Add to favorites**.
- **Sort:** hold OK on a favorite, then **Move up**, **Move down** or **Move to top**.

### Save titles for later
Open the movie or series and choose **My list**. The list is in the menu under **My list**.

### Make your own channel lists
1. Open **Live TV > New channel list** and give it a name.
2. Hold OK on a channel and choose the list.
3. In the player press Left to reach your lists. Zapping stays inside the list.

Hold OK on a list to rename or delete it.

### Start with one channel
Hold OK on the channel in **Live TV** and choose **Set as start channel**. It plays at every start until you choose **Remove start channel**.

### Hide languages and categories
Open **Settings > Genres & categories**. There are three levels:

| Tab | What it does | Reload needed |
|---|---|---|
| **Content languages** | Languages that are switched off are not loaded. Best for speed | Yes |
| **Ignore groups** | Hides everything with one prefix, for example "TR" | No |
| **Show and hide categories** | Hides single categories. You can search and switch all hits | No |

### Sort categories
1. Hold OK on a category and choose **Move with Up/Down**.
2. Move it and press OK. **Provider order** brings the old order back.

### Make a category private
Hold OK on the category and choose **Make private**. Its titles leave no history and appear only inside this category.

### Use genres instead of provider categories
Open **Settings > Genres & categories > Automatic genres**. You need a TMDB key. The first run takes some minutes. Libraries over 60,000 titles are too large: load fewer languages.

### Get categories such as heists or time travel
Switch on **Settings > Genres & categories > Smart categories > Use smart categories**. You need a TMDB key, and the app asks before it loads the lists. **Anime hub** on the same page adds an own menu entry for anime.

### Use several playlists together
1. Add the second playlist.
2. Open **Movies** or **Series** and choose the playlist button at the top. In **Live TV** choose **Playlist** at the top of the categories.
3. Tick the playlists you want, or **All playlists**. Each area has its own choice.

The same movie appears only once. Every extra playlist needs more memory.

### Load only live TV or only movies
Open **Settings > Playlists**, choose **Edit** on the playlist and switch **Live TV**, **Movies** or **Series** off.

### Add a backup server
If your provider gave you a second address: **Settings > Playlists > Edit > + Backup server**. When the first server is down, the app switches by itself. This is for Xtream logins.

### See when the subscription ends
**Settings > Playlists** shows the date if your provider sends it. If not, set it yourself: **Edit > End date**. You get a reminder 7 days, 1 day and the day before.

### Bring lists from Trakt, Letterboxd or MyAnimeList
- **Trakt:** **Settings > Import & Trakt > Connect Trakt**, then sign in on the phone. The app only reads and never changes your Trakt account.
- **Letterboxd:** import the ZIP or CSV export. **MyAnimeList:** import the XML export.
- **MDBList:** add a key and a list under **Settings > API keys**. Up to 10 lists.

Only titles that are in your playlist appear.

---

## Set up

### Add posters and ratings
1. Create a free account at themoviedb.org. Open Settings > API there and copy the key.
2. Open **Settings > API keys**. **Enter on phone** saves you the typing.
3. Paste it as **TMDB API key (v3)** and choose **Save and check**. To delete a stored key later, choose the red X behind its field and confirm.
4. Restart the app once.

For IMDb and Rotten Tomatoes add an OMDb key, for more ratings an MDBList key. All are free. Steps with links: [README](../README.md#your-own-api-keys-optional).

### Change the look
| You want | Open |
|---|---|
| A complete style in one click | **Settings > Design and color > Style** |
| Another color | **Settings > Design and color > Color theme** |
| Another look of the selected element | **Settings > Design and color > Focus** |
| Bigger text | **Settings > Design and color > Font size** |
| Everything bigger or smaller | **Settings > Design and color > Display size** |
| Larger or smaller posters | **Settings > Customize home > Card size** |
| Menu on the right or at the top | **Settings > Menu > Position** |
| Names next to the menu icons | **Settings > Menu > Always with text** |
| Edges cut off by the TV | **Settings > Design and color > Adjust screen edge** |

The real app stands next to these settings and shows every change at once. OK keeps a value, Back drops it. **Undo** takes back one step after the other.

Faster for the page you are on: the **Quick settings** button at the end of the header.

### Build your own home page
1. Open **Settings > Customize home**.
2. OK picks up a row, Up and Down move it, OK drops it. The eye to the right shows or hides the row.

You prefer the simple home page? Choose **Classic** under **Settings > Customize home > Start page**.

### Change the menu
Open **Settings > Menu**. It works like the home page. **Search**, the TV guide and **Archive** are hidden at first. **Home** and **Settings** always stay.

### Set up profiles and a PIN
1. **Settings > Profiles > Add profile**. Up to five. Each has its own history, favorites and settings. **Choose picture** gives it a picture.
2. **Add PIN** locks a profile.
3. **Settings > Parental controls > Set PIN**, then switch on **Hide adult content**.

Detection looks for words in names and is not a complete filter. For children also hide categories.

### Set up Simple Mode
A very simple screen with large tiles, for parents and grandparents.
1. Open **Settings > Simple Mode**.
2. Pick channels, movies and series. Without a choice your favorites are shown.
3. Optional: switch on **PIN when leaving**.
4. Choose **Start Simple Mode**.

To leave: choose **Exit Simple Mode** at the very bottom, or hold Back for 10 seconds. On a phone: touch and hold the title. PIN forgotten? Choose **Forgot the PIN?** and hold the button for 10 seconds.

### Start the app with the TV
1. Switch on **Settings > General > Open when the device starts**.
2. Choose **Open setting** and allow **Display over other apps**.
3. Go back: the app checks by itself.
4. No settings page opens? **Instructions** shows the way by hand, including an `adb` command.

Some Fire TV models block this. The app cannot change it.

### Use the color keys
Red, green, yellow and blue are free at first. You assign them on the phone, or on the TV under **Settings > General > Remote**.
1. Open the [phone page](#use-the-phone-as-remote-and-keyboard), then **Setup > Color keys**.
2. Choose what a key does on **Press** and on **Hold**, for example **Last channel**, **TV guide** or **A channel …**. The actions are sorted into **Player**, **Live TV**, **Movies and series** and **General**.

No color keys on your remote? They also work on the phone remote.

### Give the keys of your TV remote their own function

1. Open **Settings > General > Remote**.
2. Choose a key, then **Press** or **Hold**, then the action. OK and the arrows only have a hold, for the Live TV player.
3. A key is missing? Choose **Add key** and press it. If nothing happens, the device keeps that key for itself.

To undo everything, choose **Reset all keys**, or hold Back for 5 seconds in the player.

### Refresh the playlist by itself
**Settings > Playlists > Update automatically**. At first: daily at 04:00. A single playlist can have its own plan under **Edit**. An update waits while something is playing.

### Use your own TV guide
1. Enter the XMLTV address under **Settings > Live TV & guide** and choose **Save & load**. Separate several addresses with spaces.
2. Yours should win over the provider? Switch on **Use my own TV guide first**.
3. One channel shows the wrong program? Hold OK on it, then **Choose TV guide …**. The right program at the wrong time: **Time offset in the TV guide …**.

### Use a VPN or another DNS server
Both are under **Settings > General**.
- **VPN:** download a WireGuard file (`.conf`) from your VPN provider and choose it. "Kill switch" (off by default) blocks the internet of this app while the VPN is not connected. It does not cover other apps, external players or the device.
- **DNS server:** pick Cloudflare, Google, Quad9 or your own address, then **Test DNS**. It does not apply to the video stream itself.

---

## Devices

### Use the phone as remote and keyboard
1. Phone and TV must be on the same Wi-Fi.
2. Open **Phone search** at the bottom of the menu and scan the QR code.
3. Enter the code shown on the TV.

Now you can steer the TV, search, start titles, add playlists and enter keys. No app needed. Details: [PHONE.md](PHONE.md).

### Type on the TV with the phone keyboard
1. Connect the phone once as above (**Phone search** in the menu).
2. On the TV, move to any input field, for example the search, a playlist address or an API key.
3. The phone page shows **Type with your phone** with the name of the field. Type, paste or dictate, then **Done**.

Addresses, keys and passwords are never shown on the phone; what you type replaces them. A PIN is entered with the remote only.

### Make a backup
Open **Settings > Backup** and choose a tab:

| Tab | Good for |
|---|---|
| **Google Drive** | Automatic, every day, several TVs |
| **Phone (Wi-Fi)** | Moving to a new device without an account |
| **File** | A USB stick or your own folder |

Playlists and logins are only inside if you choose it. A file with playlists contains your passwords. Never share a backup file.

### Move to a new TV
1. **Old TV:** **Settings > Backup > Phone (Wi-Fi) > Start transfer over Wi-Fi**. Scan the code and download the backup, with playlists if you like.
2. **New TV:** on the **Add playlist** page choose **Restore backup**, then **From phone or computer (Wi-Fi)**.
3. Upload the file. The app restarts.

Recordings, downloads and the MDBList key do not move with it.

### Keep several TVs in sync
1. On each TV open **Settings > Backup > Google Drive > Connect with Google**.
2. Open google.com/device on the phone and enter the code from the TV.
3. Switch on live sync on each TV. Favorites and history now follow you.

Want the playlists in Drive too? Set a sync password with at least 8 characters. Nobody can restore it if you forget it.

### Undo a restore
**Settings > Backup > Google Drive > Undo last restore**. The app makes a safety copy before every restore from Drive.

### Reset something
- One page: **Reset this page** on the settings page, or **Reset** next to **Undo** on the pages for the look.
- Everything: **Settings > Reset all**. Playlists, favorites, history and the PIN stay.
- Only the playlist: **Settings > Playlists > Reload playlist from scratch**.

### Report a problem
1. Open **Settings > Diagnostics > Open on phone** and copy the report. It contains no addresses, user names or passwords, but the name of your playlist.
2. Post it on [GitHub](https://github.com/Emrodev/IPVIO-Stream/issues/new/choose) or [Reddit](https://www.reddit.com/r/ipvio) with your device and what you did last.
