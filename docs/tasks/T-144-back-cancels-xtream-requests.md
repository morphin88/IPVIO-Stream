# T-144 – Back during a load also cancels Xtream interface requests

## Goal

Pressing Back twice during a playlist load must stop the load, including the Xtream interface requests that are still running. This was written as part of T-140 (commit `dcef2f5`) and is split out here because it changes the IPTV core. Probable cause of 'Back does nothing', **not confirmed on a device**.

## Changes

- `app/src/main/java/com/ipvio/stream/PlaylistStore.kt`: own OkHttp dispatcher for the Xtream interface requests; `cancel()` calls `cancelAll()` (already written on this branch, commit `dcef2f5`; review and approval pending).
- `docs/BEHAVIOUR-REGISTER.md`: B-100 mentions it; check that the entry names it.
- `app/src/test/java/com/ipvio/stream/`: test for the cancel logic if it can be put into a `*Logic.kt` file: TBD.

## Not changed

Player, EPG, stored names and keys, the loading screen look, the load flow itself beyond the cancel.

## Acceptance criteria

1. Back twice during an Xtream load ends the load within a few seconds and the app returns to the previous screen.
2. Back twice during an M3U load still ends the load.
3. A load that is not cancelled still finishes and the playlist is complete.
4. No change to stored data.

## Risks

- `PlaylistStore.kt` is a protected area (IPTV core).
- A shared dispatcher change could cancel requests of a second playlist or of the guide: TBD, check the callers.
- Not confirmed on a device that this is the cause.

## Documentation

`CHANGELOG.md` (one line), `docs/BEHAVIOUR-REGISTER.md` (B-100 or a new entry).

## Test results

- Everything: not run (plan only, no code written for this task yet unless stated in Goal).

## Status

Needs maintainer approval before implementation.

planned
