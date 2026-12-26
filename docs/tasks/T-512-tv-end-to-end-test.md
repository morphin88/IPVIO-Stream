# T-512 – End-to-end test on an Android TV emulator

## Goal
One command that plays through the app like a user and shows which behaviours are broken.

## Changes
- `tools/device-test/tv_e2e.py` (new): device, remote keys, screen reading, mock server, report.
- `tools/device-test/tv_e2e_scenarios.py` (new): nine scenarios, list in `docs/TESTING.md`.
- `docs/testing/mock/mock_iptv.py`, `replica.py`: switches `vod_dead_after_kb`, `vod_long`, `stalker_link_fail`, `replica_front`; every second Stalker channel has a `localhost` placeholder address, as on real portals.

## Not changed
The app. No CI workflow.

## Acceptance criteria
1. A run on a fresh emulator needs no manual step.
2. Each scenario for a fixed bug fails on a build without the fix and passes with it.
3. Nothing but the test build's data is changed on the device.

## Risks
The script reads English texts and relies on the layout of the search page, so changes there can need an update. A run clears the data of the test build.

## Documentation
`docs/TESTING.md`, `docs/testing/mock/README.md`.

## Test results
- Complete run on an emulator with T-489 and T-511 in one build: 9 of 9 pass. `dev` without them fails P2, P3, S1 and F3, as expected.
- `api_check.py`: 28 of 28 pass.
- Not run: a real TV.

## Status
Done.
