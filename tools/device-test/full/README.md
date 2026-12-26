# Full device test of the audit build (T-611)

You need one file: [`../full-device-test.ps1`](../full-device-test.ps1). On the Windows PC:

    powershell -ExecutionPolicy Bypass -File .\full-device-test.ps1

It asks for the stick's IP address, your playlist address (Enter skips it) and a `y`. It fetches adb, Python, ffmpeg, the
test tool and the test app into `ipvio-device-test\` next to the file, then runs alone and opens the report. The first time,
GitHub asks you to sign in (artifacts of CI need it) and the TV asks to allow the computer. If your app shows a profile
picker or a PIN, you are asked to choose on the TV, about 5 to 10 minutes after the start.

`-SafeOnly` runs only set A and speed. `-Resume` goes on after an abort.

`-Night` runs set A, speed and then a long run of the test app with your playlist until `-Hours` (default 6) are over, at
least one hour of it: channel changes, rewind, pause, Home and back, Movies, Series, a movie start, search and restarts.
No test provider and no test videos; set B is left out. Everything plays from your provider, one stream at a time. The
report counts failures, crashes and "app isn't responding" and lists the memory per stretch of live TV.

`-Speed` runs only the speed test, three rounds in turns on both apps with your playlist: cold start; frames and memory
while Home, Live TV, Movies and Series are moved through; OK until sound for a channel and a movie. Test app only: three
playlist imports and the app's own timing of 20 channel openings. The table is printed and saved as `SPEED.txt`.

`-All` does everything in one start: set A on both apps, the speed test, set B against the test provider and the long
run with your playlist, within `-Hours` (default 10, the long run at least one hour). `RESULT.txt` has the verdict, the
speed table and the failed steps without names or addresses.

## What it does

- **Set A, on your installed app and on the test app:** Home rows, menu pages, Live TV with channel changes, pause, rewind,
  Home and back, Movies and Series, movie and person page, a movie start (15 s), search, settings (looked at only), cold
  start, frames and memory. Your app is only started, stopped, looked at and moved in. The list of allowed actions is in
  `safeset.py` (`Guard`, `Walk.ok_*`); `test_safeset.py` checks it. Traces that cannot be avoided: the last channel,
  channels in the history, the two letters in the search history.
- **Set B, test app only, against the mock provider:** the scenarios of `tv_e2e` and `scenarios.py`.

## Reading the report

`WORSE` = fails in the test app, passed in yours. `N/A` = the page or button is not there or could not be reached safely.
`FAIL` can also be a mistake of the test: look at the picture first. The pictures show your channels; the file stays on your PC.
