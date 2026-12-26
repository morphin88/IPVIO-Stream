# T-575 Recordings end when they should, leave room on the storage and keep the device awake

Findings S7-01, S7-02, S7-04, S7-05, S7-08, S7-14, S7-15, S7-16 and the first two parts of S7-09 (`docs/audit/stage-7-player-screens.md`).

## Goal
A recording ends at its end time, never fills the storage, is not lost by a second one of the same name, and does not stand still because
the device sleeps. Screens, texts and keys stay as they are.

## Findings, checked in the code
| ID | Holds? | Result |
|---|---|---|
| S7-01 without data a recording never ends | yes | fixed |
| S7-02 nothing keeps the CPU and Wi-Fi awake | yes in the code; the effect depends on the device | fixed |
| S7-04 a recording fills the storage | yes. The live buffer did its part: its size was worked out once at its start, so it went on growing after the recording had ended | fixed in both |
| S7-05 `stopService` before `onStartCommand` | yes in the code; the crash itself was not provoked | fixed |
| S7-08 same name, same minute: the file is emptied | yes | fixed |
| S7-09 time limit of Android 15, refused foreground | yes in the code | first two parts fixed; another service type is for the maintainer |
| S7-14 stopped while it catches up: the rest is lost | yes | fixed |
| S7-15 "Delete" on a running recording leaves an info file, may queue an upload | yes | fixed |
| S7-16 info file written on the main thread | yes | fixed |

## Change
1. **End (S7-01).** The recording's read from the live buffer comes back after 0.5 s without data; the copy then looks at the end time and at
   "stop". Reads of the player have no limit and wait as before. The copy loop moved to the new `RecordLogic.kt`, so that it can be tested.
2. **Storage (S7-04).** The free space is asked before the first byte and then every 16 MB. With less than 300 MB (the value needed to start) the
   recording ends and its file is closed properly. It counts as broken off, so it is not copied to Google Drive by itself, as after a full
   storage before. The live buffer asks at each new piece (16 MB): with less than 400 MB free, the reserve it already had, it does not grow
   any more; a new piece replaces the oldest one. It grows again when there is room.
3. **Last part (S7-14).** On "stop" and at the end time the copy goes on up to the byte the buffer had reached at that moment, for 10 s at most.
   Normally that is a few milliseconds. The thread is no longer interrupted.
4. **Names (S7-08).** When the name exists, or a recording that runs has it, the new file gets " (2)", " (3)" and so on. The info file follows.
5. **Delete (S7-15).** A deleted recording stops at once without its last part, leaves no file and queues no upload.
6. **Main thread (S7-16).** The info file is written by the copy thread, before the recording's file exists.
7. **Service (S7-05, S7-09).** The service ends itself, up to the last start it has seen; nobody calls `stopService` any more. When Android refuses
   the foreground, the service stops and the recording goes on as long as the app lives, as before. After Android's time limit every
   recording carries an error and is not taken for a complete one.
8. **Awake (S7-02).** The service holds one partial wake lock and one Wi-Fi lock for all recordings. Let go when the last recording has
   ended, on the time limit, when the service ends, and by themselves 70 s after the planned end of the last recording (24 h at most).

## Affected files
`Recorder.kt`, `LiveTap.kt` (`read`, one line in `append`, `trim`), `TapLogic.kt` (`limit`), new `RecordLogic.kt`, new test `RecordLogicTest.kt`.
No manifest, no stored key, no folder, no text.

## Decisions
- **The locks belong to the service, not to the copy thread.** They end with it in every case. Without a foreground service the device may
  sleep as before.
- **10 s for the last part.** At 20 MB/s these are 200 MB. A recording on a very slow stick can still lose the rest, as before, but it ends.
- **The reasons are not shown.** They are only kept in memory; showing them is S7-13.

## Risks
- The device uses more power during a recording with the screen off. That is the purpose.
- With almost full storage rewind reaches less far back than set, instead of the buffer breaking.
- The notification stays until the last part is copied, at most 10 s after "stop".

## Not done
- S7-03 (4 GB limit of FAT32), S7-13 (showing the reason) and another service type for S7-09 are for the maintainer.
- When Android clears the app's cache while a recording still catches up, the missing pieces are asked for again and again without a pause
  until the recording ends. Known from reading only, as before this change.
- From Android 14 on the system treats this kind of Wi-Fi lock as "low latency", which may have no effect with the screen off. A cable is not
  affected. The player has the same limit.

## Review before the merge
- Found: with little free space the live buffer still grew by one piece (16 MB) at each new one, because the limit was taken before the
  last piece over the old limit was deleted (the data from a connection does not end where a piece ends). Fixed with one `trim()` in
  `LiveTap.append`; `RecordLogicTest` has a test for it that failed before.
- The player's read from the buffer has no limit and waits as before (test).
- The wake lock is let go after the last recording, on Android's time limit, when the service ends and by itself. Checked with a temporary
  Robolectric test (4 cases, passed), not kept because Robolectric is no dependency of the project. The Wi-Fi lock is let go in the same
  function; checked by reading only.
- Unverified: what Android does when the foreground is refused and the service then stops itself. Only a device can show it.

## Test results
Full unit tests and debug build after the merge; counts in `docs/audit/AUDIT-STATE.md`. Not device tested.

## Status
Done in code, device test open.

## Texts for the shared files

### CHANGELOG.md
- Recordings (T-575, B-855): a recording now ends at its end time even when the channel or the network is gone; before, it could run on for days. It ends properly when only 300 MB are free instead of filling the storage, and the rewind buffer stops growing below 400 MB. Not device tested.
- Recordings (T-575, B-855): the device keeps its processor and Wi-Fi awake while something is recorded, also after leaving the player or in standby. Not device tested.
- Recordings (T-575, B-855): two recordings of the same name in the same minute no longer overwrite each other; the second file gets "(2)". A recording stopped while it still copies the older part from the rewind buffer keeps that part. A deleted running recording leaves nothing behind. A possible crash when a recording ends right after its start is fixed. Not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-855 Recordings: end, free space, awake, names (T-575)

- Expected (end): a recording ends at its end time or on "stop" also when no data comes. What the live buffer had reached at that moment is still copied, for 10 s at most. The player's reads from the buffer wait without a limit as before.
- Expected (storage): a recording ends when less than 300 MB are free; its file is complete up to there and can be played, and it is not copied to Google Drive by itself. With less than 400 MB free the live buffer does not grow any more.
- Expected (awake): one wake lock and one Wi-Fi lock while something is recorded, none afterwards: after the end, "stop", an error, Android's time limit and the end of the service, at the latest 70 s after the planned end.
- Expected (files): an existing recording is never overwritten; a new one of the same name gets " (2)". Deleting a running recording removes its file and its info file.
- Expected (service): it ends itself; `stopService` is not called. When Android refuses the foreground, the recording goes on as long as the app lives.
- Marker: `tap.read(at, buf, 0, len, raf, idx, READ_WAIT_MS)` in `app/src/main/java/com/ipvio/stream/RecordLogic.kt`
- Marker: `if (free() < RESERVE) return NO_SPACE` in `app/src/main/java/com/ipvio/stream/RecordLogic.kt`
- Marker: `limit = TapLogic.limit(maxBytes, pos - start, dir.usableSpace)` in `app/src/main/java/com/ipvio/stream/LiveTap.kt`
- Marker: `r.stopByte = r.tap.written` in `app/src/main/java/com/ipvio/stream/Recorder.kt`
- Marker: `if (r.deleted) removeFiles(r.file)` in `app/src/main/java/com/ipvio/stream/Recorder.kt`
- Marker: `stopSelf(lastStart)` in `app/src/main/java/com/ipvio/stream/Recorder.kt`
- Marker: `if (open.isEmpty() || !ok) stopNow() else keepAwake(` in `app/src/main/java/com/ipvio/stream/Recorder.kt`
- Test steps (**not device tested**, Fire TV first): 1. Record a channel, leave the player, switch the TV off for 20 minutes: the recording is complete, without gaps. 2. Record a show that ends in a few minutes, unplug the network: the recording is over at its end time (plus overrun), the notification is gone. 3. "Rewind live TV" on, watch for 10 minutes, record, stop after 2 seconds: the recording begins at the start of the show or of the buffer and reaches to the stop. 4. Record, stop, record again within the same minute: two entries, both play. 5. Delete a running recording in Settings > Live TV: it is gone and does not come back. 6. Storage with about 1 GB free: the recording ends by itself, plays, and the app still saves settings.
- Status: JVM tests for the copy loop; service and locks not proven; **not device tested**.

### docs/TESTING.md
| T455 | Recordings (T-575): `RecordLogicTest` (end time and stop without data, the player's read without a limit, last part after stop and after the end time, limit for a slow storage, reserve of free space, delete, free file name, time limit of the locks, size of the live buffer with little space). Device steps: B-855 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no message and no operation changes.

### docs/tasks/WORK_STATE.md
- T-575 recordings: end, storage, awake, names (B-855, TESTING T455): done in code. Open: device test, first a recording with the TV switched off. For the maintainer: S7-03, S7-13, service type of S7-09.
