# T-532 – Live TV fallback: own fallback channels per channel, and faster switching on hangs or failed start

## Goal

Live TV keeps playing when a channel fails.

1. The viewer can choose up to three fallback channels for a live channel.
2. The player moves to the next source much sooner when a channel hangs or does not start.

Current behaviour, read in the code on `dev` (not measured on a device):

- Switching on live channels needs "Live TV: other quality on stutter" (off by default).
- Sources are only the variants with the same base name and language (`PlayerScreen.kt`, `liveAlts`).
- Rebuffering switches after 3 pauses in 2 minutes (`StallLogic`).
- A live channel that hangs is reconnected without limit; this path never switches source
  (`PlayerRecoveryLogic.onStall`).
- A live channel with a retryable error is retried 50 times (20 or 100 by setting) before the source changes. With the
  pauses of `LiveRecoverLogic.retryDelayMs` that is about 7.5 minutes of pauses alone at the normal level. Permanent HTTP
  errors and decoder errors switch at once (with exceptions for 401/403).

Approved behaviour (maintainer, 24 Dec 2026: 5 s instead of 8 s), only with the existing switch on and at least one other source:

| Case | Behaviour |
|---|---|
| Channel does not start | next source after 10 s without picture, or after 3 failed attempts |
| Picture hangs | next source after 5 s |
| Repeated rebuffering | unchanged (3 in 2 minutes) |
| All sources tried | reconnect as today, no endless rotation |

Order of sources: own fallbacks first (in the chosen order), then the automatic quality variants.
Without the switch, or with no other source, the behaviour stays exactly as today.
Only one stream is open at a time. The switch is visible (loading circle and notice), not seamless.

Subtasks, in this order: (a) faster switching with the automatic variants, (b) own fallback channels. (b) depends on (a).

## Changes

All paths under `app/src/main/java/com/ipvio/stream/` unless noted.

- New `LiveFallbackLogic.kt`: source order and the time and attempt limits, no Android imports, so JVM tests cover it.
- New `LiveFallbacks.kt`: stores the chosen channel IDs per channel and profile in a new SharedPreferences file
  `ipvio_fallbacks`.
- `PlayerScreen.kt`: build the source list from the new logic; call `switchSource` from the hang watchdog and from the
  error path before the retry limit is used up. The watchdog runs every 5 s today and needs a finer timer for the limits.
- `LiveTab.kt` (`ChannelMenu`, also used by `PlayerLive.kt`): entry to add, order and remove fallback channels.
- `Backup.kt`: add `ipvio_fallbacks` to `NAMES`.
- `SettingsExtra.kt`: description of the switch mentions hangs, failed start and own fallbacks (the label stays).
- `Dict*.kt`: new and changed texts in every UI language.
- New `app/src/test/java/com/ipvio/stream/LiveFallbackLogicTest.kt`.

## Not changed

- Existing SharedPreferences names and keys (`live_fallback` keeps its name and default "off").
- Existing backup JSON keys and file formats; `NAMES` only gains one entry.
- Manifest components, phone-remote routes.
- Playlist sources (Xtream, Stalker, M3U), EPG, host failover.
- Movies, series and catch-up: same limits as today.

## Acceptance criteria

1. With the switch off, live playback behaves as before (retries, reconnects, messages).
2. With the switch on and one source only, live playback behaves as before.
3. A channel that does not start moves to the next source within the confirmed limit and shows a notice.
4. A picture that hangs moves to the next source within the confirmed limit.
5. Own fallbacks are used first, in the chosen order, even with a different channel name.
6. Each source is tried once per channel visit; afterwards there is no rotation loop.
7. Zapping during a pending switch cancels it.
8. Own fallbacks survive an app restart and are contained in backup and restore.
9. A fallback channel that is no longer in the playlist is skipped without an error.
10. Never more than one playback connection is opened by this feature.

## Risks

- Player core: the change touches the reconnect logic of T-093, T-222 and T-489.
- Limits that are too short leave a channel that would have recovered, for example on slow internet.
- Fast switching opens new connections quickly. Providers with one connection may answer 401/403 while the old one is
  still counted; the existing limit retries must not be cut short by the new limits.
- A lower quality or a different channel stays until the viewer changes the channel.
- Whether channel IDs stay the same after a playlist reload is **unverified**; check before storing them.
- Whether profile deletion and Drive sync pick up the new file through `NAMES` is **unverified**.

## Documentation

- `CHANGELOG.md`: one entry under `## Unreleased`.
- `docs/BEHAVIOUR-REGISTER.md`: new entry, and check the entries for live reconnects.
- `docs/PLAYER.md`, `docs/FEATURES.md`, `docs/TESTING.md`.

## Test results

- `LiveFallbackLogicTest` (kotlinc and JUnit 4.13.2, without Gradle): passed, 3 tests
- `behaviour-check.sh`, `ui-check.sh`, `focus-check.py`, `untranslated-check.py`: no findings
- Gradle unit tests and build: not run (CI on the pull request)
- Device test (Fire TV): not run

## Status

Approved by the maintainer on 24 Dec 2026. Implemented, not built with Gradle, not device tested.
