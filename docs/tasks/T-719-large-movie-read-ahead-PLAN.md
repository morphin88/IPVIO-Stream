# T-719 – Larger read-ahead for movies with a high bitrate (issue #586, plan)

## Goal

Fewer interruptions in 4K movies when provider or network slow down for a while.

## Finding

- Byte limit of the player buffer: 14 MB, 28 MB or at most 64 MB by memory class (`Mem.bufferPlan`, `BufferLogic.byteLimit`), raised for a high announced bitrate within the heap (`BufferTuneLogic`, `OnDemandLoadControl`). 64 MB at 80 Mbit/s are about 6 seconds.
- Media3 keeps the buffer in Java arrays, so a larger one costs heap.
- `ByteBuffer.allocateDirect` is no way out on Android as far as known: its memory counts to the app heap too (**verify in the Android source or documentation**). Memory outside the heap: `android.os.SharedMemory` (API 27 and newer) or a memory-mapped file.

## Step 1: measure

The diagnostics report gets, per movie playback: bitrate, byte limit, seconds in the buffer when the interruption began, seconds until it went on. No address, title or account in it. Reuse the existing counter.

## Step 2: read-ahead, off by default

- New switch under Settings > Player: larger read-ahead for movies (beta), **off**. Nothing changes for users who do not switch it on.
- A `DataSource` between player and network: one upstream connection, a thread that keeps reading into a ring outside the Java heap, the player reads from the ring.
- Only movies and episodes over HTTP(S) with a known length. Not for live, archive, recordings, downloads, HLS or DASH.
- Memory only, no storage (no wear, no free-space question): 0 on the two smaller memory classes, at most 128 MB on the largest one and never more than a fixed share of the free memory; when memory is short it gives the ring back and plays on as before.
- Seek inside the ring: from memory. Outside: the ring is emptied and the upstream opened at the new place; the old connection is closed first (providers often allow one).
- Errors of the upstream reach the player only when the ring is empty, unchanged in type, so that retry, source switch and host change work as before (`HostFailover`, `PlaybackTuningLogic`).
- `close()` ends thread and connection at once: next episode, source switch, leaving the player.
- Ring arithmetic in `ReadAheadLogic.kt` without Android, with JVM tests (wrap-around, end of file, seek in and out, error order, close while waiting).
- VesperTV has a similar part (GPL-3.0); compare, do not copy without naming the source as the other ported files do.

## Not in this task

Several connections at once, storage cache, default on.

## Risks

Player core. Thread or connection left open: the provider reports "too many connections". Memory pressure on boxes with little free RAM. It does not help when the line is permanently slower than the movie.

## Acceptance criteria

1. Switch off: the chain of data sources is the same as before. 2. Never two upstream connections of one playback. 3. Device test by the maintainer before it can become the default.

## Documentation

CHANGELOG, PLAYER.md, SETTINGS, PRIVACY only if the report changes what it says, TECH-DEBT row 17, register entry **B-1131**, TESTING row T719, WEBSITE row, this file.

## Checked before the implementation (2026-12-29)

Sources: Android 15 SDK sources (`source-35_r01.zip`), Media3 1.11.1 sources from Google's Maven repository.

| Finding of the plan | Result |
|---|---|
| Byte limit "at most 64 MB" | **Wrong for the largest memory class.** Its plan has no byte limit (`Mem.bufferPlan` = -1), so Media3's own target applies (about 140 MB for video and audio, `DefaultLoadControl.DEFAULT_VIDEO_BUFFER_SIZE` and `DEFAULT_AUDIO_BUFFER_SIZE`). 14 MB and 28 MB (up to 64 MB with a larger buffer mode) apply to the two smaller classes. |
| `ByteBuffer.allocateDirect` counts to the app heap | Confirmed: `DirectByteBuffer.MemoryRef` allocates a `byte[]` with `VMRuntime.newNonMovableArray`. `SharedMemory.map` uses `mmap`, outside the heap. |
| Media3 keeps the buffer in Java arrays | Confirmed (`DefaultAllocator`: `new byte[]`). |
| "Seconds in the buffer when the interruption began" | Near 0 by definition (playback stops when the buffer is empty). Step 1 also reports the most that was buffered before. |
| "Seek inside the ring: from memory" together with "`close()` ends thread and connection at once" | **Not possible together.** `ProgressiveMediaPeriod` closes the data source before every new position, seeks included, and a `DataSource` cannot tell that `close()` from the last one. See step 2. |

## Step 2 as built (differences from the plan)

- **No seeking inside the ring.** `close()` ends thread, connection and ring at once, so a jump outside the player's own buffer
  behaves exactly as without the switch. Keeping the bytes across `close()` would mean memory or a connection living on with no
  owner; not done.
- The ring starts only after 8 MB of one open, so header and index reads and files read in short pieces never start one.
- "Movie file" is told by the `Icy-MetaData` request header of `ProgressiveMediaPeriod`; without it nothing changes.
- A ring is given back at once; the rest is then asked for again at the same place (old connection closed first). It is also
  given back when the app goes to the background (`Mem.trim`).
- The 2 GB class gets no ring, as planned. Devices sold with 3 GB usually report less than 3072 MB and fall into it (**not
  measured**), so in practice the switch works from about 4 GB.
- VesperTV's source was not looked at or copied.

## Status

Step 1 and step 2 implemented; the switch is off by default. Register B-1131, TESTING T719, docs PLAYER, SETTINGS, TECH-DEBT 17,
WEBSITE. PRIVACY unchanged (it does not describe the report's lines). Run locally: `MovieBufferLogicTest`,
`ReadAheadLogicTest`, `ReadAheadPipeTest`, `PlaybackSummaryLogicTest`; `ReadAhead.kt` type-checked against Android 35 and
Media3 1.11.1; behaviour, UI, focus and translation checks. CI (build.yml run 52516644321 on 3ed6d22, after merging the
base branch): unit tests, debug and bench APK green. The run before the merge failed only on two tests that were already red on
the base commit 25bfe45.

**Device test:** the maintainer reported the device test as passed (2026-12-29); device, build and single steps not recorded. The switch stays off by default; making it the default is the maintainer's decision.
