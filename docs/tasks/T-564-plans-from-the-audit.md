# T-564 Plans from the audit of 2026-12-24

Status: **waiting for decisions of the maintainer.** Nothing of this file is built.
Each point was left out of the night run because it changes stored data, the screen or a rule that was set on purpose
(limits of the skill `app-audit`). The findings with their paths through the code are in `docs/audit/stage-<N>-*.md`.

## Goal
One decision per point. Each accepted point becomes its own task with its own ID.

## Data and privacy, in order of importance

| Point | Problem | Recommendation | What it changes |
|---|---|---|---|
| P-1 (S3-01) | The daily Drive backup and the live sync keep their switch under one key (`auto` in `ipvio_drive`). One switch moves the other. A user who switches live sync off also loses the daily backup, without a message | A key of its own for the daily backup, read once from `auto` while the new key is missing. Existing users keep both states as they are now; after that the switches are separate | One new stored key. Decision: may a device on which `auto` is on keep both functions on |
| P-2 (S3-02) | A new profile gets the number of the deleted one | A counter in `ipvio_profiles` that never gives a number twice. T-554 clears the sync log only | The counter alone is not enough: with live sync, profiles made on two devices still meet under one number, so first decide how devices match profiles (plan in the task file T-554). One new stored key. The new profile no longer takes over the old lists from another device |
| P-3 (S3-05) | Continue watching stores the full stream address, with the login in it for Xtream. It goes into "Create backup", the Drive backup without a password and the live sync file. The page says that logins are only in the backup with playlists | Leave the address out on export and in the sync, look it up from the list by id when playback starts. A series must load its episodes first. Until then `docs/SECURITY.md` should list it | Start of a resumed title (`MainActivity.kt`, `Store.kt`). Pull request #380 has a version of it |
| P-4 (S3-12) | Restoring only favourites or history matches profiles by number, so it can replace the data of somebody else | Match by name, and show the names before the restore | Text on the restore page. Same question as the live sync by number (T-526) |
| P-5 (S1-04) | A profile change ends the process; a running recording stops without a word | Ask first: "A recording is running" | A new question on the screen |
| P-6 (S1-15) | The next profile with the same number takes over the finished downloads of the deleted one | With P-2 this no longer happens, but the files stay on the device. Ask on deletion whether the downloads go too | A new question. Deletes video files |
| P-7 (S2-05, S5-13) | A raw list that was cut by a power loss cannot be told from a complete one by its size | Store the expected size in the `.info` file. T-547 already writes the file through to the storage before the rename | Addition to a cache format |
| P-8 (S2-26) | Counts, content choice and mode of a deleted playlist stay | Remove them with the playlist, unless the same playlist is still there | Stored keys |

## Player and network

| Point | Problem | Recommendation | What it changes |
|---|---|---|---|
| P-9 (S6-04) | With "Rewind live TV" on, the live buffer goes on loading and writing after Home. At 8 Mbit/s that is about 3.6 GB per hour (calculated) | Release the buffer some minutes after Home, start it again on return. A recording keeps its own hold | What ran before Home can no longer be rewound after that time |
| P-10 (S6-16) | A 4K film that stutters because of a slow line counts against the device; after two times the automatic quality stays at Full HD | Count only errors of the video decoder, as pull request #377 does | Devices that really are too slow learn nothing from stutter |
| P-11 (S3-06) | A recording upload of more than about 10 minutes is stopped by the system, starts again at byte 0 and is never marked as uploaded. The time limit is the documented behaviour of Android, not observed here | Run the upload as long-running work with a notification | A new notification, a manifest entry for the service type |
| P-12 (S5-04) | "Download only the chosen categories": a category whose answer is no list is skipped, and the shorter list replaces the stored one | First only count and write it to Diagnostics. Refuse the load after a provider has confirmed what an empty category looks like | Could block loads that work today |

## Screen

| Point | Problem | Recommendation | What it changes |
|---|---|---|---|
| P-13 (S1-14) | After a change of the system language or the font size the app asks for the profile again | Ask only on a real start. A profile with a PIN is always asked | Start of the app |
| P-14 (S1-20) | A profile with a PIN can be deleted without the PIN | Ask for the PIN | A new question |
| P-15 (S10-04) | After pull request #506 "Last modified" and "Recently added" give the same order for a list loaded through the API | Keep it, and explain it in the answer to #479. Two different orders need a second stored date | Text only, or a format change |
| P-16 (S10-06) | In database mode the "Category" filter offers folder rows; picking one gives a part of the folder or "No results" | Leave the folder rows out of this menu | Entries go away from a menu |
| P-17 (S9-14) | The Home row "Top 10 today" is built from the weekly list of TMDB, in the order of the playlist and with movies first; titles are asked in German only | Use the order of TMDB, mix movies and series, ask in the app language too | The row and the big picture change for everybody |
| P-18 (S5-08) | Search does not find titles written in decorative letters (full width, bold, small capitals) | Plan in the task file T-570: key file version 3. Decide it before the next release, so that the search keys are rebuilt only once | Every device rebuilds the search keys once |

## Affected files, risks, tests
Per point, once it is accepted. P-1, P-2 and P-3 touch user data and need a test with the stored values of an existing user.

## Documentation needed
P-3: `docs/SECURITY.md`, `docs/GOOGLE_DRIVE.md`. P-1: `docs/GOOGLE_DRIVE.md`. P-5, P-6, P-9, P-13, P-14: rows in `docs/WEBSITE.md`.
