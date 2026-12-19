## Highlights
- New: Discover suggests five titles from your playlist for your mood and time
- Three OK presses: mood, time, movies or series
- Play, More like this, Not interested or My list on each suggestion
- Needs a TMDB key; switch it off in Settings > Discover

## New
- **Discover**: a new menu entry that suggests up to five movies or series from your own playlist. Choose a mood (or "Surprise me"), how much time you have and whether you want movies, series or both. Each suggestion shows why it was picked.
- On a suggestion: "Play" starts it (a series opens its detail page), "More like this" looks for similar titles in your playlist, "Not interested" keeps a title out of later suggestions, "My list" saves it, "Next" shows another title.
- The first time you open Discover, a short intro explains it and asks: "Turn on Discover", "Customize" or "Skip for now". New installs see the same question once after adding the first playlist.
- **Settings > Discover** (group "Account"): "Use Discover", "Show the menu entry when Discover is off", "Mood choice (MoodPicker)", "Personal suggestions", "Learn from my reactions", "Show explanations", "Use history and progress", and "Reset recommendation profile" / "Clear recommendation history". Everything is stored per profile.
- Your Discover settings and reactions are part of "Create backup", the transfer over Wi-Fi and the Google Drive backup. They are restored with "Settings, profiles and hidden items".

## Good to know
- If you already use a TMDB key, the new "Discover" entry appears in the menu after the update, in front of "Settings". You can hide it: open Discover and choose "Skip for now", or switch "Use Discover" off in Settings > Discover.
- Discover needs a working TMDB key (Settings > API keys). Without one it shows "No TMDB key" and sends no request.
- Suggestions only come from titles that already have movie data (from the automatic genre detection). With few such titles you get fewer suggestions and a note about the low coverage.
- When Discover is off, nothing runs in the background. Your Discover data is kept until you reset or clear it.
- The first suggestions on a very large playlist can take a moment while Discover collects the titles; the time on a Fire TV stick is not measured yet.
- "Update automatically" in Settings > Discover has no effect yet.
- The new texts are translated into every app language but not yet checked by native speakers.
- Install over the old version; playlists, favorites, history and settings are kept (same signature). Backups made with older versions restore as before.

**Full list of changes:** see `CHANGELOG.md`.

<!--
DRAFT, not a release file. User-facing Discover sections for the next release notes (CLAUDE.md section 18).
When the release is prepared: copy the parts below into the release notes file of that version (made from the
template), merge them with the notes of the other changes in that version, choose the four highlights of the whole release (at most 300 characters
together), and delete this file in the same change. The release workflow and the pre-release check only read the file named after the version.
Recheck before the release: D3 reading (Discover on by default for profiles with a working TMDB key), place of "Discover"
in the menu (in front of "Settings"), whether "Update automatically" is wired by then, native-speaker review of the texts,
and the measured times on a Fire TV (none yet).
-->
