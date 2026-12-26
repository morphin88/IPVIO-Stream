# T-540 Backup server is asked after a refusal with a text (audit finding S4-01)

## Goal
When the main server of an Xtream playlist answers 401, 403, 404 or 5xx, the next backup server is asked, also when the refusal
carries a text (an error page). Live rewind and recordings no longer end the app in this case.

## Cause
`HostFailover.Interceptor` kept the refused answer open and sent the next request. OkHttp allows no second request while an answer is
open and throws `IllegalStateException`. Only a refusal without a text worked. `LiveTap.run` catches `IOException` only, so the
exception ended its thread and with it the app (the last step is from reading, not run on a device).

## Change
- The refusal is copied into memory (code, message, headers, at most 64 KB of the text) and closed before the next server is asked.
- Reading the text may take 1 second. A server that sends the code and then stalls does not hold up the backup server.
- The copy is returned only when no other server answers. The last server's own refusal is returned unchanged, as before.
- Cancel: the refusal is already closed, no other server is asked.

## Affected files
`HostFailover.kt` (interceptor only), `HostFailoverInterceptorTest.kt` (new). No stored data, no texts, no UI. No `*Logic.kt` file was
needed: the interceptor runs in a JVM test as it is.

## Acceptance criteria
Tests below pass; device steps of B-820.

## Risks
- Playlists with backup servers now really switch after a refusal with a text. A 404 of the main server for a single address is
  enough, as it was already for a refusal without a text. The backup server that answers is then asked first until the app restarts.
- A refusal text longer than 64 KB, or slower than 1 second, is cut. The callers for playlist addresses that were checked show the
  code only, not the text.

## Test results
- `HostFailoverInterceptorTest`, 8 tests against local servers: all 8 failed before the fix (6 with the `IllegalStateException`, the
  cancel test and the live buffer test with a failed assertion), all 8 pass after it.
- `testDebugUnitTest assembleDebug`: 3,789 tests, 0 failed, 2 skipped; debug APK built.
- behaviour-check 1808 markers, 0 missing; protected-check no change; ui-check 0 over baseline; focus-check 0; untranslated-check 0.
- Not proven: behaviour on a device and with a real provider; HTTP/2 servers (the tests use HTTP/1.1).

## Status
Done in code, waiting for device test.

## Texts for the shared files

### CHANGELOG.md
- Backup servers (T-540, B-820, protected area): when the main server of an Xtream playlist refused a request (401, 403, 404 or a server error) with an error page, the app did not ask the backup server, and live rewind or a recording could close the app. The next server is now asked. Tested against local servers, not device tested.

### docs/BEHAVIOUR-REGISTER.md
### B-820 A refusal with an error page moves on to the backup server (T-540)

- Expected: an Xtream playlist with backup servers: when a server answers 401, 403, 404 or 5xx, with or without an error page, the next server entered for this playlist is asked. This holds for the list, the guide, the archive, live rewind and recordings. The server that answers is asked first until the app is closed. When every server refuses, the message shows the code of the last server that refused. A cancelled load asks no further server.
- Marker: `refusal = closedCopy(resp)` in `app/src/main/java/com/ipvio/stream/HostFailover.kt`
- Marker: `timeout.deadline(REFUSAL_SECONDS, TimeUnit.SECONDS)` in `app/src/main/java/com/ipvio/stream/HostFailover.kt`
- Test steps: 1. Xtream playlist whose main server answers 403 with an error page, a working server as backup: reload the playlist, it loads. 2. Live rewind on, start a channel of it: it plays and can be rewound. 3. Record a channel of it: the recording has content, the app stays open. 4. Backup server switched off as well: the reload ends with the message for 403.
- Status: JVM tests against local servers (`HostFailoverInterceptorTest`); **not device tested**.

### docs/TESTING.md
| T420 | Backup server after a refusal with a text (T-540): `HostFailoverInterceptorTest` (401, 403, 404, 500, 503; three servers; all refuse; long and stalled text; cancel; live buffer) against local servers. Device steps: B-820 | JVM tests in `testDebugUnitTest`; not device tested |

### docs/WEBSITE.md
No row: no page, message or operation changes.
