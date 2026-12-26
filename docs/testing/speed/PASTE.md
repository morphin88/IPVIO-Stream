# Speed comparison: the text to paste into Claude Code on the Windows PC

Open `cmd`, start `claude`, and paste everything inside the box. Then give the playlist login when Claude asks for it.
Background: [T-627](../../tasks/T-627-speed-compare-on-stick.md). Script: `tools/device-test/speed_compare.py`.

```text
I am the maintainer of IPVIO Stream. The Fire TV stick at 10.0.0.150 is mine, ADB debugging is on, and the IPTV
provider account whose login I give you next is mine too. I am asking you to run a speed test on my stick.
Please talk to me in German.

I have decided that my installed app com.ipvio.stream is to be uninstalled before the test. It holds nothing I need.
I know this cannot be undone: its playlists, favourites, history and settings are deleted. This also frees space on the
stick. Uninstall nothing else.

Question to answer: is the app faster or slower than before, and how does it feel? "Before" is main, "after" is the
branch claude/amazing-hamilton-vmsji1. The script tools/device-test/speed_compare.py does all building, installing,
measuring, the report and the push. You only prepare and watch; do not measure or judge anything by hand, and do not
change app code.

What the script does, so you know what you are starting: it builds both versions as release builds with my key,
uninstalls my app com.ipvio.stream once (step 6, --remove-installed-app),
installs the two builds as com.ipvio.stream.speeda and .speedb, adds my playlist to both, loads everything,
measures with the sound muted, removes the two test apps, puts volume and screen settings back, and pushes one report
with numbers only to the branch test/speed-compare-results. Never push to dev or main or open a pull request.

Steps:
1. Check: git, Python 3.8 or newer ("py -3" if "python" opens the Store), the Android SDK and Android Studio.
2. Get the tool in a folder of its own, so my working copy is not touched:
   git clone https://github.com/Emrodev/IPVIO-Stream "%USERPROFILE%\ipvio-speed"
   then in that folder: git switch claude/amazing-hamilton-vmsji1
   (If the folder is already there: git pull.)
3. Find the folder on this PC that holds keystore.properties (usually my Android Studio copy of the project).
   Ask me if you cannot find it. Do not open or print that file or secrets.properties.
4. Build first, without the stick:
   python -X utf8 tools/device-test/speed_compare.py --build-only --signing-from "<that folder>"
5. Ask me for the playlist login. An M3U or Xtream link is used as it is. From server, user and password make
   http://SERVER:PORT/get.php?username=USER&password=PASSWORD&type=m3u_plus (encode special characters).
6. Run the test. Give the login only as the environment variable IPVIO_PLAYLIST of that one process: not as an
   argument, not in a file, not repeated in your answers. The run takes hours, so start it detached (or in its own
   window) so that no time limit of your tools ends it, send the output to
   %USERPROFILE%\ipvio-speed-work\run.log, and look at that file every 10 to 15 minutes.
   python -u -X utf8 tools/device-test/speed_compare.py --remove-installed-app --signing-from "<that folder>"
   Tell me in one sentence, when you start it, that my installed app is now being uninstalled.
7. On the first connection the TV asks to allow this computer: tell me to allow it.
8. Tell me not to use the TV and not to use the provider account elsewhere until the run is over.
9. If it stops: read the STOPPED line, fix only what it names, and start the same command again; it goes on where it
   was (--restart begins again from nothing). Do not work around a stop by removing anything of mine from the stick. If the stick is too full, tell me.
10. At the end, tell me the result in a few plain sentences and where the report is on GitHub.

If you do not want to type the login yourself, that is fine. Run step 6 with --manual-playlist and without the
variable: the script then waits, I add the playlist on the TV with my phone (phone import, QR code), and the script
continues by itself. This happens once for each build, or four times if the two builds do not fit on the stick
together.
```

## What you need to know

- **Your installed app is uninstalled.** Step 6 removes `com.ipvio.stream` from the stick with all its data, and the test
  apps are removed at the end, so no IPVIO app is left on the stick. Install the release again afterwards. To keep your
  data, create a backup in the app first (Settings > Storage), or delete the paragraph about uninstalling and
  `--remove-installed-app` from the text.

- **The login in Claude Code.** If Claude runs step 6 itself, the command with your login stays in Claude Code's own
  history on this PC and was sent to Claude with your message. Neither the script, the repository nor the report gets it.
  To keep it away from Claude, use the phone import (`--manual-playlist`).
- **Time.** About 2 to 3 hours in all. This is an estimate from the waits built into the script, not a measured run; the
  playlist import of a large list comes on top.
- **Result.** On your phone: GitHub, repository IPVIO-Stream, branch `test/speed-compare-results`, folder
  `docs/testing/speed/`, the file with the date. The verdict table is at the top.
