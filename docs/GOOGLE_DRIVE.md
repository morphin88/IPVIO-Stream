# Google Drive device sync (optional)

Since 1.4.2 IPVIO Stream can sync its data between devices over the user's Google Drive
(Settings > Backup > Google Drive). Every device uploads only its own file, so no device overwrites another one.
Restoring is always a manual step: pick a backup, see what it contains, choose the areas, confirm.

What travels:

- Favorites and lists, history and continue watching, settings, profiles and hidden items
- Since Discover (backup list entry `ipvio_discover`): the Discover settings and recommendation profile of every profile
  (switches, liked and "Not interested" titles, mood counts, recent suggestions). They are restored with "Settings, profiles
  and hidden items". The Discover title cache is not uploaded; it is built again on the device. Older backups without
  Discover data leave the current Discover data as it is.
- Optionally the playlists (with backup servers) and own API keys, **encrypted** with a sync password chosen by the
  user (AES-256-GCM, key from PBKDF2-HMAC-SHA256). Without the password nobody can read them, not even Google.
- Never: the parental control PIN and the update state stay on the device.

Stream addresses of "Continue watching" are not uploaded (T-622): for Xtream they contain the user name and password. The
backup and the live-sync file carry each resume point (title, position, episode) with an empty address, and playback looks
the address up from the playlist by the title's id. A series loads its episodes first. So a resumed title needs the same
playlist on the other device; if the episode is not in it, the app says so and keeps the entry. A movie that was watched in
another language version and arrives on a new device resumes in the language of the title itself. Restoring and merging
never replace an address stored on the device with an empty one for the same episode. Backup files made by earlier versions
still contain the addresses and can be restored as before; delete them in Drive if the login in them matters. Every synced
device needs the update, because an older version still writes addresses into its own live file.

Before every restore the app saves the current data on the device; "Undo last restore" brings it back.

Sign-in works like on other TV apps: the TV shows a code (and a QR code for the page), you confirm it on your phone
at google.com/device. This also works on Fire TV, which has no Google services.

The app only uses the scope `https://www.googleapis.com/auth/drive.file`: it creates the folder **IPVIO Stream Sync**
in the user's Drive and can only see the folder and files it created itself, nothing else.
(The hidden app folder, scope `drive.appdata`, is refused by Google in the TV sign-in with `invalid_scope`.)

Backup page (T-335, rebuilt by T-376b, B-426): Settings > System > Backup has the tabs "Google Drive", "Phone (Wi-Fi)" and "File".
The Google Drive tab appears only when the BuildConfig values below are set. Not connected: "Connect with Google". Connected:
one line says whether playlists and logins are included (encrypted), which depends on a valid sync password (8 characters or more);
then the sync password field, one "Back up to Drive now" button (all categories, with playlists when the password is valid;
without one it asks once: "Back up with playlists" or "Back up without playlists"), "Restore from Google Drive", live sync,
the daily automatic backup and "Disconnect from Google". The earlier second pair of Drive buttons in the Backup tab was removed:
its save button never included playlists. A restore card has its own password field when the chosen backup has encrypted playlists
and no working password is known. A backup without playlists says so on the card before "Restore" (T-376d); after the restart a one-time note tells the result. The BuildConfig fields `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`, the Drive scope and the
backup keys are unchanged.

Live sync and the daily automatic backup are two independent switches, stored per device in `ipvio_drive`: live sync under
`auto`, the daily backup under `auto_daily` (T-621). Before this change both used `auto`, so one switch moved the other. On a
device that has no `auto_daily` yet, it is filled once from `auto`, so both switches keep the state they had; from then on
each one changes only its own value. Neither key is part of a backup.

## Live sync (T-690, #576)

Live sync ("Live sync" in the Drive tab, switched on per device) keeps devices in step without a button. Each device writes
only its own file `ipvio_live_<device>.json` (format 3) and merges the files of the others. No backup is restored.

"Favorites and lists" and "History and continue watching" are merged and written while the app runs. Under "Sync more areas"
there are further areas, each **off by default**:

| Switch | What travels |
| --- | --- |
| Playlists and logins | playlists with backup servers, expiry date and identifier, own API keys. Only with a sync password, encrypted |
| Your own lists and groups | own channel lists, sublists, favorite categories of Movies and Series, favorite teams |
| Hidden categories and channels | hidden, ignored and private categories, hidden languages, language filter |
| Order of categories, channels and favorites | order and sort of categories, order of favorites and the watch list |
| TV guide and channel mapping | own guide switches, own choice of guide channel, fallback channels, chosen channels of games. The address of an own guide only with a sync password, encrypted |
| Profiles | new profiles and their names; Kids profiles stay on their device |
| App and playback settings | a fixed list of settings (start, language, clock, subtitles, audio language, design colors, sidebar, home layout, Sports Hub and more) |

Rules:

- Changes of other devices in these areas are **applied at the next start of the app**. The Drive tab then says "Changes from
  other devices are waiting." with "Restart now". Before writing, the app saves the data ("Undo last applied changes").
- Changes of different entries are all kept. For the same entry the newer change wins (device clocks are trusted).
- A device that switches an area on keeps its own entries; where another device already has the same entry, that value wins.
  Switching an area off and on again joins it anew.
- **Playlists, profiles and settings are never removed by the sync.** What is removed on one device stays on the others and
  does not come back on the device where it was removed. Removed entries of hidden categories, own lists and guide choices are
  removed on the others too. Private categories are not made public on a profile with a PIN.
- Not synced: parental control PIN, TMDB consent, smart categories, VPN, DNS, TLS exceptions, downloads, recordings, screen
  fit, text size, cards per row, autostart, remote colour keys, sound and decoder settings, buffer learning, audio delay.
- Wrong or missing sync password: the encrypted areas are neither read nor changed; the Drive tab says so. Offline: nothing is
  written; changes made meanwhile are noted and sent later.
- The new areas are extra fields (`ext`, `secure`) of the live file. Older app versions read only `logs` and ignore them.
- "Undo last applied changes" does not undo playback engine settings and sublists, and keeps added playlists.

Without the two values below the Google Drive tab (and "From Google Drive" on the first start) shows only a note that Google Drive is not set up in this build. The transfer over Wi-Fi
(Settings > Backup > Phone (Wi-Fi)) always works without any setup.

## Setup (once, free)

1. Open the [Google Cloud Console](https://console.cloud.google.com/) and create a project (e.g. "IPVIO Stream").
   Do not add a billing account, it is not needed.
2. **APIs & Services > Library**: enable the **Google Drive API**.
3. **Google Auth Platform** (OAuth consent screen):
   - User type **External**, app name "IPVIO Stream", your e-mail as support and developer contact.
   - Data access / scopes: add `.../auth/drive.file` (non-sensitive, no security assessment needed).
   - While the app is in "Testing", only the **test users** you add here can sign in (up to 100). Add your own Google account.
     To let everybody sign in, publish the app (Google may check name, logo and privacy policy).
4. **Clients > Create client**
   - Application type: **TVs and Limited Input devices**
   - Copy the **Client ID** and **Client secret**.
5. In the project root, in `secrets.properties` (ignored by Git):

```properties
GOOGLE_CLIENT_ID=1234567890-abc.apps.googleusercontent.com
GOOGLE_CLIENT_SECRET=GOCSPX-...
```

6. Build the app again. Settings > Backup now shows **Google Drive > Connect with Google**.

For this client type Google does not treat the client secret as a real secret (it is part of every APK), but keep it
out of the repository anyway. Since 1.4.3 the release build gets the two values from the GitHub secrets
`GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET`, so the official release APK shows the Google Drive section. Your own builds need the values above.

The two secrets are entered in the GitHub repository under Settings > Secrets and variables > Actions. `release.yml` stops before
the build if one of them is missing or has no letter or digit (T-499), so no official release goes out without Google Drive.
