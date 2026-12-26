# Final report of the app audit, 24 December 2026

For an evening with a TV stick. Branch `audit/night-2026-12-24`. Sources: the stage files and reviews in `docs/audit/`, `AUDIT-STATE.md`,
the task files in `docs/tasks/` and `docs/BEHAVIOUR-REGISTER.md`.

## a. In short

- All stages read (1 to 18 code, 19 to 21 across the app, 22 summary): 414 findings, 49 high, 168 medium, 197 low, none critical.
- 69 tasks merged, T-540 to T-610 (without T-564, which holds plans only, and T-582, which was split into T-597 to T-608).
- Tests: 3,781 on `dev` at the start, 4,521 now; 0 failed, 2 skipped. Debug build ok.
- Behaviour check: 1,808 markers at the start, 2,164 now, none missing. Protected names, UI, focus and translation checks clean.
- English check: no German in texts or comments. It lists existing German dictionary keys that stand on changed lines.
- Not done: release build, Android Lint, CI on this branch, any speed measurement, the open points in section e.
- **Nothing is device tested.** Nothing went to `dev`, `main` or `gh-pages`; no pull request, no release.

## b. What users get

**Crashes**
- Rewind or fast-forward right after a channel change, the "Archive" page with doubled entries, "Assign channel" after a playlist refresh and
  an automatic trailer on a device without a working WebView no longer end the app.

**Lost data**
- Stored playlists are replaced in one step, so a power cut leaves the old or the new list.
- The start load is no longer pushed aside by the hourly job; "Delete" always deletes.
- A failed request no longer shortens a portal playlist. A damaged playlist database is noticed and built again.
- A restore writes all or nothing and deletes nothing on other devices; a deleted profile leaves no sync log behind.
- Adding or editing a playlist keeps its backup servers, identifier and content choice.

**Player**
- A portal channel gets a new address when it reconnects; "Try again" comes after about 30 to 50 s (calculated) instead of endless loading.
- Returning to the app goes live (or stays where you rewound to); a paused channel stays paused after a reconnect.
- Multi view and second picture pause in the background and come back.

**Live TV and guide**
- A guide download that breaks off keeps the rest; one load at a time; no doubled programmes.
- Current programme and cursor follow the time; windows on top of Live TV keep the cursor.

**Playlists and portals**
- Backup servers are asked after a refusal. The chosen identifier is used for guide, catch-up and title requests.
- One portal login at a time; a channel start stops asking at the account's stream limit. A live buffer uses one connection per channel.

**Sports**
- One channel search for all, game pages follow kick-off and running games, the cursor stays on its game, no crash in "Assign channel".

**Downloads and recordings**
- "Move and restart" finishes after you leave the page or press Home and no longer deletes files of the target.
- Recordings end at their end time, keep the device awake and get separate names. A Drive copy counts only when Drive has the whole file.

**Settings and backup**
- "Clear" keeps the open playlist. Category pages see the whole database. Private titles stay out of history, "Continue watching" and lists.

**Speed and memory** (work removed, **nothing measured**)
- Much less work on the main thread for list changes, Home, sorting, search, guide, metadata, sports and downloads; old lists are freed.

## c. What you may notice (object if you do not want it)

Player and live
- A channel that never gets ready offers "Try again", "Previous channel" and "Back" from the third round while it keeps retrying (B-823);
  Simple Mode then shows its "channel not available" screen. After many ended streams: "The provider has stopped sending data."
- The video quality panel scrolls on TV; "Open externally" uses the resolved address; "Record" does nothing, without a message, until a
  portal has answered after a channel change.
- Second picture and multi view pause in the background (also under a system window) and reopen ended streams; multi view keeps the screen on.
- "Phone search", "Choose TV guide" and the list name window hold the cursor on TV. While one is open over the player, colour keys and other
  keys such as play or pause do nothing (T-601). The server line on the VPN page can appear a moment late.
- A "Play" from the phone that the TV cannot take up within 60 s is dropped.

Home, lists, search, detail
- Private titles are hidden from history, "Continue watching", start channel and colour keys. Favorite channel cards are one row per entry.
- Another category starts at its first title; movies with "Last modified" as default sort open with "Recently added".
- Search: Up from the number row with nothing above stays; Down from category tiles goes to results; the cursor stays on a result row.
- Detail and person pages keep the cursor while loading; ratings are asked once. Automatic trailers pause 10 minutes after a failure.

Settings, downloads, sports
- Settings > Memory > "Clear" keeps the shown playlist and then shows the size of what stays, not 0 (T-598).
- "Reset" of the design also resets the background. Category counts come from the whole database, category rows appear in steps, the cursor
  leaves a button that disappears, "Recordings" appears after the folder is read, the app language shows the chosen value at once.
- A move or restore restarts the app even after you left the page; a fully refused batch of episodes shows the reason.
- A saved address keeps its backup servers and identifier unless you change them.
- Sports: channel buttons stay while the guide changes, channel names can appear a moment later, open pages update running games.

Once after the update
- The TV guide is downloaded once more. Shows shortly after midnight stand on the right day after a clock change.

## d. Device tests, most important first

Fire TV first. The debug build installs next to the released app and starts empty; test 1 needs a build of this branch signed with the release
key. **Make a backup before you start.** Full steps: `docs/BEHAVIOUR-REGISTER.md` under the B number.

**Must be done before the merge into `dev`**
1. Install over the released version, open, restart the device: playlists, favourites, history and profiles are there (B-828, B-853, B-850).
2. Create a backup, change favourites, restore, "Undo last restore"; load a 1.5.8 backup; pick a wrong file: all behaves (B-838, B-840).
3. Two devices with live sync: add and remove favourites, restore on one, delete and add a profile: nothing disappears (B-838, B-839, B-834).
4. Reload a large playlist; pull the plug while saving; search during a reload: old or new list, never empty (B-827, B-829, B-850).
5. Rename, switch, show additionally, delete a playlist, force-stop, reopen; add a saved address again: all kept (B-860, B-877).
6. Phone page with four playlists: delete the first, at once the second: exactly these two are gone (B-871).
7. Settings > Memory > "Clear", then open Movies, an old category, search, restart: everything is there (B-878).
8. Record, zap away, come back; record a show that ends soon and unplug the network: complete, ends on time (B-855, B-826).
9. Two downloads; "Move and restart" to a stick and back, leaving the page and pressing Home: both play offline (B-872).
10. Copy a short recording to Google Drive, once with the network cut: "In Drive" only for a complete file (B-841).
11. Start channels, zap, "Rewind live TV" on and rewind at once: the app stays open (B-836).
12. Unplug 20 s during a channel and a movie: both go on. A dead channel: buttons after about 30 to 50 s, Back works (B-823, B-822).
13. Home while live and back after 3 s: live picture. Pause, Home, 20 s: still paused. Record right after a zap (B-856, B-881).
14. Multi view and second picture, press Home: sound stops; back after 20 s: pictures return (B-837).
15. Portal playlist: channels, movies, episodes play; zap ten times; reload with the network cut: nothing shorter (B-821, B-879, B-822).
16. Detail page and person page: change season, "Jump to episode", Back from an actor: cursor never lost, loading ends (B-868).
17. Private category: title not in history, "Continue watching" or imported lists (B-843, B-875).

**Should**
18. Guide: cut the network during a reload, second guide address, a second playlist with another identifier: nothing missing (B-846, B-880).
19. "Archive" page: scroll, change day and channel (B-845).
20. Live TV and player: phone search, TV guide choice, new list name, profile picker, reminder card: cursor stays and returns (B-881).
21. Home and hubs: same rows as before, "Recently added", current programme on cards (B-854, B-851, B-858, B-859, B-832).
22. Movies and Series: category, sort, filters, language; portal counts after more titles load (B-830, B-831, B-833, B-885, B-890).
23. Live TV left open over a change of programme; return from the player; channel list in the player (B-848, B-857, B-849).
24. Search: type fast, portal search, programme search, guide search: no dead keys, cursor stays (B-863, B-864, B-847).
25. Sports Hub: a game before kick-off and live, "Assign channel", league page after Home, a team alert (B-873, B-874, B-883).
26. Hold the Menu key in "Continue watching" and on a card: one action only (B-870).
27. Phone "Play" with the app in front and with it in the background; QR code with VPN on (B-882).
28. Reminder due while the app is open, another just after leaving it (B-880).

**When there is time**
29. Own DNS server and a wrong address (B-824). 30. Trakt offline and "Disconnect Trakt" during a sync (B-842).
31. MDBList lists and new episodes (B-869). 32. Discover, smart categories, posters and ratings (B-865, B-867, B-825).
33. A device without WebView (B-866). 34. Damaged database and full storage (B-861, B-852).
35. Leave the app, return: Watch Next, recommendation row, resume (B-886, B-835). 36. English search without results (B-876).
37. Compare speed on the Fire TV with the runs in `docs/quality/`.

## e. Open decisions, ranked

**High**
1. **S16-02** queued downloads stand still after every start. Recommendation: start the download service when something is queued, after item 5.
2. **S19-01** Back on Downloads and in several Discover states leaves the app at once. Recommendation: Back goes to the menu, then Home, as elsewhere.
3. **S12-02** (not device tested) search result rows can swap under Down, so later rows are not reached. Recommendation: order by the best hit, not by the focused card.
4. **S7-03** (not device tested) a recording stops silently at 4 GB on a FAT32 stick. Recommendation: warn now; a second file needs a plan.

**Medium**
5. **S16-09** downloads of one profile are listed in the others. Recommendation: store the profile with each download (plan in T-592).
6. **S21-01 and T-607** nine settings files are not in the backup (guide address, audio, playback, playlist mode and refresh, section, subtitles,
   VOD, reminders). Recommendation: decide per file; add the guide address first, after deciding about a login inside it.
7. **Live buffer in the background** keeps its provider connection until the player page is left (older than the audit). Recommendation: release
   it with plan P-9 (S6-04).
8. **S2-17 and S6-10** a login that works through the API can still end at 401/403; a movie ends at the first 401/403 (S6-10 unverified).
   Recommendation: S2-17 try the list in the remaining case; S6-10 allow one or two tries with a pause.
9. **S15-08** one code counter for all devices on the phone pages. Recommendation: count per device address.
10. **S14-04** both reset buttons leave some settings. Recommendation: add the missing ones.
11. **W-02, W-03** the texts name a menu path and a page that do not exist. Recommendation: fix the texts.
12. **S10-12** no sign of work while sorting or filtering (a new choice ends the earlier pass since T-610). Recommendation: decide whether to show
    one; it is a visible change.
13. **S17-09, S17-10** alerts ignore "Live results" off and switched-off leagues. Recommendation: let the switches stop them.
14. **S21-03** two retry rules exist, the tested one is not the one used. Recommendation: decide which is meant and remove the other.
15. **S4-07 after "429", S4-11** (T-599): one more request after "429"; reading a portal's channel list entry by entry. Recommendation: keep
    both until portal logs or a device comparison show a need.
16. **The 18 plans** in `docs/tasks/T-564-plans-from-the-audit.md` (four are high: P-1, P-3, P-9, P-11; P-18 before the next release).

**Small**
17. Sleep timer: after a reconnect the channel stays paused but the screen can stay on. Recommendation: keep the timer's state while reconnecting.
18. `kotlin-0.0.1.tar.gz` is tracked in the repository root and no use was found. Recommendation: remove it.
19. `build.yml` has no `permissions:` block (S21-13) and parts of `CLAUDE.md` sections 5 and 12 are out of date (S21-12). Recommendation: fix both.
20. Visible or risky points left for you: S1-03, S7-09, S7-12, S7-13, S7-17, S7-19, S7-20, S8-18, S8-31, S11-03 (b, c), S11-05, S11-11, S11-15,
    S11-19, S11-21, S11-25, S12-12, S12-14, S12-18 to 20, S13-02, S13-03, S13-06, S13-08, S13-11 to 14, S13-18, S13-19, S14-07, S15-11, S15-15,
    S16-22 to 24, S19-04 to 06, S1-16, S1-18, S1-19, S1-21, S2-20, S3-23, S3-24, S3-28, S5-11, S6-18, S9-17, W-04 to W-12, pull request 381.
    Recommendation: take S13-02, S13-03, S7-12 and S7-13 first (all medium); details are in the stage files.

## f. Known limits and risks

- Everything rests on reading the code, JVM tests and a few Robolectric runs. Focus, timing, providers, memory and TV performance are unproven.
- Parts that are done only in part (also on the list in `AUDIT-STATE.md`):
  - S2-04: a late keystore is covered in database mode only when the whole list is on the device (T-548).
  - S2-14: if the stored list cannot be built for lack of memory at the start, the app still ends (T-549).
  - S1-05: in database mode the movie source index is not rebuilt after a return (T-555).
  - S18-05: a game of a switched-off league does not change on an open page (T-603).
- Portals: stream limit and blocked logins were tried against a small local portal only. A portal that frees a stuck stream only on a new
  login now recovers later (T-599).
- A provider that refuses the chosen identifier with 4xx is asked twice for guide data (T-600).
- Database search: an index that cannot be built for lack of memory leaves "searching" on the screen, as on `dev` (final review B).

**How it gets into `dev`.** The branch is 484 commits ahead of `dev`; `app/src/main` has 259 changed files (+9,231 / -2,316 lines). `dev` has not
moved since its last merge into the branch (`d04ab02f`). Recommendation: **one pull request**, merged after block 1 of the tests. Many tasks
changed the same files one after the other (playlist store, player, Home), and only the combined state was built and tested; parts would have to
be cut out and tested again. The price is a large review and that one faulty task is reverted by its merge commit, not with a whole part.
CI runs for the first time with that pull request. Check the open pull requests for conflicts before merging. Release notes, version number and
website rows are release work and are not part of this branch.
