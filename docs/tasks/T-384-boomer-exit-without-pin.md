# T-384 - Boomer Mode cannot be left after a restore without a PIN

## Goal
Boomer Mode can always be left on a device that has no PIN.

## Cause (from the code, not reproduced on a device)
A backup and a sync carry `ipvio_boomer` (with `on`), but never the PIN (`Backup.kt`, `DEVICE_ONLY_KEYS`). `Parental.verifyFor` returns false when no PIN is stored, so no entry was ever accepted.

## Change
- New pure `BoomerExitLogic.onExitGesture(pinSet)`; `BoomerHome` uses it for both exit gestures.

## Not changed
The PIN stays device-only. With a PIN the exit works as before. No stored key changes.

## Risks
On a device without a PIN the exit gesture is not protected. Boomer Mode started in the settings always has a PIN, so this only concerns restored or synced devices.

## Status
Implemented; test results in `docs/tasks/WORK_STATE.md`. Not device tested.
