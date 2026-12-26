# T-561 Drive upload of a recording continues at the byte Drive confirms

Finding S3-07 (`docs/audit/stage-3-stored-data.md`).

## Goal
The list shows "In Drive" only when Drive has the complete file. When Drive stores a part of a piece, the upload goes on at the byte that
Drive confirms.

## Cause (from the code, reproduced with a local server, not observed with Drive)
`DriveSync.uploadFile` moved on with `maxOf(offset + n, nextOffset(Range))`:
- a partly stored piece was skipped to its end, so the next piece left a gap;
- a 308 ("not finished") on the last piece set the position to the end, the loop ended without an error, and the worker marked the recording
  as uploaded. A user who trusts that may delete the local file.

## Change
- New `DriveUploadLogic` (no Android imports): `send` is the loop taken out of `DriveSync.uploadFile`, `confirmed` reads the `Range` header.
- 308: the next piece starts at the confirmed byte. No `Range` header means nothing is stored: from the beginning.
- 200 or 201 is the only way out as done. When every byte is confirmed but the file is not finished, an empty request
  (`Content-Range: bytes */<total>`) asks for the state.
- Five answers in a row that bring the upload no further end it as a network failure (waits of 1, 2, 3 and 4 s in between); the worker then
  tries again as for any network failure. The count starts again when Drive confirms more than ever before in this upload.
- A `Range` header that cannot be right (not from byte 0, more than was sent, unreadable) ends the upload with `GOOGLE 308`.
- An upload in which every piece is stored sends the same requests as before. No log line, no stored key, no text changed.
- `DriveRecUpload.kt` needed no change: it marks the recording only when `uploadFile` returns without an error.

## Compared with pull request #379
Same idea; its text and code were read as data, nothing was copied. Taken over after checking: the empty state request at the end and a limit for
answers without progress (both also follow from the upload protocol), and the test cases "more confirmed than sent" and "range not from byte 0".
Different here: the loop itself is tested against a server (#379 tests only the reading of the header), the limit does not add up over a long
upload (there four such answers in the whole upload end it), there is a pause between the tries, and an unreadable header gives a Drive error
with its code.

## Affected files
`DriveUploadLogic.kt` (new), `DriveSync.kt`, `DriveUploadLogicTest.kt` (new).

## Acceptance criteria
Steps of B-841 pass.

## Risks
- The protocol was checked with Google's guides for the same upload method (YouTube, Cloud Storage, Google Data), as summarised by a web search.
  The page of the Drive API could not be opened from the build container. How often Drive stores only a part of a piece is unknown.
- The percent in the list can go back when Drive confirms less than was sent.
- A `Range` header in another form than `bytes=0-N` was accepted before and now ends the upload with an error.
- An upload that Drive never finishes was shown as done before; now it is sent again from the beginning up to two times, then the error shows.
- Recordings marked "In Drive" by an older version are not checked again.

## Not done
- S3-06 (long uploads stopped by the system): plan P-11 in `T-564-plans-from-the-audit.md`.
- A lost connection or a 5xx answer in the middle still ends the attempt; the next one starts from the beginning, as before.

## Test results
- The 12 tests were first run against the old loop: 10 failed, among them the gap and the false "done". With the change all pass.
- Gradle `testDebugUnitTest assembleDebug` in the cloud session: 4,006 tests (12 new), 0 failed, 2 skipped; debug build ok.
- behaviour-check (1,885 markers, 0 missing), protected-check, ui-check, focus-check, untranslated-check, english-check clean.
- Not run: device, a real upload to Google Drive.

## Texts for the shared files

### CHANGELOG.md, under Unreleased
- Recordings: a copy in Google Drive is shown as "In Drive" only when Google has confirmed the complete file. If Google stores only a part of a piece, the upload goes on at the confirmed byte instead of leaving a gap (T-561, B-841). Tested against a local server, not with Google Drive.

### docs/BEHAVIOUR-REGISTER.md
### B-841 A recording counts as copied only when Google Drive has the complete file (T-561)

- Expected: while a recording is copied to Google Drive (B-199), the next piece starts at the byte Drive has confirmed; the percent can go back a little. "In Drive" appears only after Drive has finished the file. When Drive confirms no progress five times in a row, the upload ends as a network failure and is tried again like every network failure. The local recording is never changed.
- Marker: `200, 201 -> null` in `app/src/main/java/com/ipvio/stream/DriveUploadLogic.kt`
- Marker: `308 -> confirmed(r.header("Range"), offset + n)` in `app/src/main/java/com/ipvio/stream/DriveUploadLogic.kt`
- Marker: `DriveUploadLogic.send(client, loc, file, total, onProgress = onProgress)` in `app/src/main/java/com/ipvio/stream/DriveSync.kt`
- Test steps (**not device tested**): 1. Connect Google Drive, copy a short recording (under 10 minutes of upload): the percent rises to 100, then "In Drive" shows. 2. Compare the size of the file in Drive with the file on the device: equal, and it plays to its end. 3. Switch the network off in the middle: "In Drive" does not appear; with the network on again the copy starts again and gets complete.

### docs/TESTING.md
| T441 | Upload of a recording to Google Drive (T-561): `DriveUploadLogicTest` (12, against a small local server that stores what it confirms: every byte sent once in the normal case, partly stored piece, partly stored last piece, all confirmed but not finished, nothing stored, everything lost, no progress ends, impossible `Range`, refused piece). Real Drive: device only, steps in B-841 | exists; run with Gradle in the cloud session; not device tested |

### docs/WEBSITE.md
No page affected.

### docs/tasks/WORK_STATE.md
- T-561 (B-841, TESTING T441): the Drive upload of a recording continues at the confirmed byte and is done only on 200 or 201. Open: a real upload on a device. Long uploads (S3-06) stay plan P-11.

## Status
Done in code, not device tested.
