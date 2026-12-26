# T-383 – Discover picks as a row on the Android TV home screen

## Goal

Show the Discover picks in the recommendations page of the Android TV home screen (a preview channel), with its own switch next
to "Continue watching on the TV home screen" (T-361). Off by default.

## Changes

- `PreviewRowLogic.kt` (new, no Android imports): picks to cards (rank as weight, at most 8, no live channel, web pictures
  only), insert/update/delete plan, when to clear, publish or keep, the seed of the day, the check of a selected card id.
- `PreviewRow.kt` (new): the picks (the Discover pool ranked with the "Surprise me" choice, a fixed seed per day, no network,
  nothing added to the Discover history); the channel (`TvContract.Channels`, `TYPE_PREVIEW`) and its cards
  (`TvContract.PreviewPrograms`); finds its own channel again after a restart or a data clear. A card carries the title id, never
  a stream address. The ids that were published (and the profile) are stored; a selected card is believed only if its id is one of
  them (the activity is exported), and the title is checked again against the parental and private-category settings.
- `MainActivity.kt`: publishes at `onStop` (the viewer left the app, so building the pool does not disturb); a selected card closes a
  running player and opens the title's page.
- `General.kt`, `SettingsHub.kt`, `DictT361.kt`: the switch and its texts (16 languages, assistant translations).

No new dependency, no new permission (`WRITE_EPG_DATA` comes with T-361), no version change.

## Limits

- Launchers show a preview channel only when it is browsable. The system home screens ask the viewer through
  `TvContract.requestChannelBrowsable`; this app does not call it yet. The launcher that was tested lists the channel without it.
- A pool is built the first time (Discover opens it too); on a TV with little memory this can take a moment after the viewer left the app.

## Tests

- JVM: `PreviewRowLogicTest`. Android TV 34 emulator: the channel and cards are listed on the launcher's recommendations page; a
  selected card that is not published, or cannot be resolved, opens the app without a crash.
- Android TV 11 device with a third-party launcher (2026-12-21): the row appeared with Discover picks a short time after the viewer
  left the app (the pool and the row are built then). Selecting a movie opened its page; the seven series opened with their
  episodes. Right after a cold start from a card, two series pages showed "The episodes could not be loaded" and only loaded when
  opened again later; the cause (slow provider answer after a cold start) is not confirmed.
- Not tried: Google TV, Fire TV, other launchers, a profile switch on screen.
