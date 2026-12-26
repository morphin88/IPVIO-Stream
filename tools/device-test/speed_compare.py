#!/usr/bin/env python3
"""T-627: is the app faster or slower than before? Compares two builds on one Fire TV stick over adb.

"Before" is origin/main (what users have), "after" is the audit branch. Both are built here with the same release build
type, the same signing key and the same secrets, and installed under their own application ids. The installed app
com.ipvio.stream is only force-stopped, unless --remove-installed-app is given: then it is uninstalled once, with all its
data, before the test. Everything is measured from outside with adb, so both builds are
measured the same way. The report holds numbers only and is pushed to the branch test/speed-compare-results.

  python tools/device-test/speed_compare.py --signing-from <folder with keystore.properties>
  (login: environment variable IPVIO_PLAYLIST, or --manual-playlist and phone import on the TV)

Python 3.8+, standard library only; needs git, a JDK and the Android SDK. See docs/testing/speed/PASTE.md.
"""
import argparse, json, os, re, shutil, subprocess, sys, time, urllib.parse, urllib.request

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, "full")]
import tv_e2e as e2e            # noqa: E402
import full_test                # noqa: E402  (Device: connect, mute, keep awake, restore)
import safeset                  # noqa: E402
import speed                    # noqa: E402

REPO = os.path.dirname(os.path.dirname(HERE))
NORMAL = safeset.NORMAL
REFS = {"A": "origin/main", "B": "origin/claude/amazing-hamilton-vmsji1"}
SIDES = {"A": "before", "B": "after"}
PKGS = {"A": NORMAL + ".speeda", "B": NORMAL + ".speedb"}
ACTIVITY = NORMAL + ".MainActivity"      # the code's package is the same in both
RESULT_BRANCH = "test/speed-compare-results"
ROUNDS = 5                # side by side: rounds per build, the order alternates
BLOCK_ROUNDS = 3          # one at a time: A, B, A, B with this many rounds per block
MB = 1024                 # df -k counts KB
NEED_ONE_MB = 700         # below this even one install with a large playlist is not tried
SPARE_MB = 400            # stays free with both installed; Android slows down when storage runs out

# metric: (text in the report, unit, smallest difference that counts). Lower is better for every one of them.
METRICS = [
    ("cold", "Cold start until the first picture", "ms", 150),
    ("content", "Start until Home shows content", "s", 1.5),
    ("return", "Back from the launcher to the app", "ms", 150),
    ("restart_keys", "Right after a restart: 24 key presses take", "s", 0.7),
    ("restart_janky", "Right after a restart: janky frames", "%", 4),
    ("restart_stalls", "Right after a restart: frames over 100 ms", "", 3),
    ("home_keys", "Home: 24 key presses take", "s", 0.7),
    ("home_janky", "Home: janky frames", "%", 4),
    ("live_keys", "Channel list: 40 key presses take", "s", 0.7),
    ("live_janky", "Channel list: janky frames", "%", 4),
    ("live_p90", "Channel list: frame time (90th percentile)", "ms", 8),
    ("live_stalls", "Channel list: frames over 100 ms", "", 3),
    ("movies_keys", "Movies: 36 key presses take", "s", 0.7),
    ("movies_janky", "Movies: janky frames", "%", 4),
    ("series_keys", "Series: 36 key presses take", "s", 0.7),
    ("series_janky", "Series: janky frames", "%", 4),
    ("open_live", "Open Live TV", "s", 1.5),
    ("open_movies", "Open Movies", "s", 1.5),
    ("open_series", "Open Series", "s", 1.5),
    ("open_epg", "Open the TV guide", "s", 1.5),
    ("open_home", "Back to Home", "s", 1.5),
    ("search", "Search: results after the last letter", "s", 1.5),
    ("sports", "Sports Hub: content shows", "s", 1.5),
    ("channel", "Channel: OK until sound", "s", 1.0),
    ("movie", "Movie: OK until sound", "s", 1.5),
    ("memory", "Memory in use after scrolling", "MB", 30),
]
BY_ID = {m[0]: m for m in METRICS}


class Stop(Exception):
    """The run cannot go on; the message tells the person what to do."""


def say(text):
    print(time.strftime("%H:%M:%S ") + text, flush=True)


# ---- the stick ----

class Stick(e2e.Tv):
    """A Tv for one of the two test ids. Commands that delete or replace anything are refused for every other app."""

    def __init__(self, serial, out):
        super().__init__(serial, out, "127.0.0.1")
        self.pkg = PKGS["A"]
        self.may_remove_installed = False     # only remove_installed_app() sets it, for its one command

    def adb(self, *args, **kw):
        check_allowed(args, self.may_remove_installed)
        return super().adb(*args, **kw)

    def use(self, app):
        self.pkg = PKGS[app]

    def pid(self):
        return self.sh("pidof " + self.pkg).strip().split(" ")[0]

    def stop(self):
        self.sh("am force-stop " + self.pkg)

    def launch(self):
        return self.sh("am start -W -n %s/%s" % (self.pkg, ACTIVITY), timeout=120)


def check_allowed(args, may_remove_installed=False):
    """Only the two test ids are removed or installed. The one exception, on request only: uninstalling the installed app."""
    words = " ".join(args)
    removal = may_remove_installed and tuple(args) == ("uninstall", NORMAL)
    if args[0] == "uninstall" and args[-1] not in PKGS.values() and not removal:
        raise safeset.Forbidden("uninstall of %s" % args[-1])
    if args[0] == "install" and not apk_app(args[-1]):
        raise safeset.Forbidden("this APK does not carry a test id: %s" % os.path.basename(args[-1]))
    if re.search(r"\bpm (clear|uninstall|install)\b|\brm -rf?\b(?! /data/local/tmp/ipvio)", words):
        raise safeset.Forbidden(words[:80])


def apk_app(apk):
    """"A" or "B" when the APK has that test id, else None."""
    import zipfile
    try:
        with zipfile.ZipFile(apk) as z:
            manifest = z.read("AndroidManifest.xml")
    except (OSError, KeyError, zipfile.BadZipFile):
        return None
    for app, pkg in PKGS.items():
        if (pkg + "\0").encode("utf-16-le") in manifest or (pkg + "\0").encode() in manifest:
            return app
    return None


def free_mb(tv):
    """Free space of the data partition in MB."""
    lines = [l.split() for l in tv.sh("df -k /data").strip().splitlines()]
    for cells in reversed(lines):
        if len(cells) >= 4 and cells[3].isdigit():
            return int(cells[3]) // MB
    raise Stop("The free space on the stick could not be read.")


def installed(tv, pkg):
    return any(l.strip() == "package:" + pkg for l in tv.sh("pm list packages " + pkg).splitlines())


def uninstall(tv, app):
    if installed(tv, PKGS[app]):
        tv.adb("uninstall", PKGS[app], timeout=180)


def remove_installed_app(tv, state, save):
    """--remove-installed-app: the normal app and all its data go, once per run. Cannot be undone."""
    if state.get("removed_installed") or not installed(tv, NORMAL):
        say("The installed app com.ipvio.stream is not on the stick (any more): nothing to remove.")
        return
    say("UNINSTALLING the installed app com.ipvio.stream and all its data from the stick (--remove-installed-app).")
    tv.may_remove_installed = True
    try:
        out = tv.adb("uninstall", NORMAL, timeout=180)
    finally:
        tv.may_remove_installed = False
    if "Success" not in out:
        raise Stop("The installed app could not be uninstalled: %s" % out.strip()[-200:])
    state["removed_installed"] = True
    save()


def install(tv, app, apk):
    """A fresh install: the test app of this side is removed first. False: no room on the stick."""
    uninstall(tv, app)
    out = tv.adb("install", "-r", apk, timeout=900)
    if "INSUFFICIENT_STORAGE" in out:
        return False
    if "Success" not in out:
        raise Stop("Installing the '%s' build failed: %s" % (SIDES[app], out.strip()[-200:]))
    tv.sh("appops set %s REQUEST_INSTALL_PACKAGES deny" % PKGS[app])
    return True


def stop_all(tv):
    """Only one app runs at a time."""
    for pkg in (NORMAL, PKGS["A"], PKGS["B"]):
        tv.sh("am force-stop " + pkg)


# ---- labels ----

EXTRA = ("Load everything", "Choose on the TV", "Start watching", "Recently added", "Live now", "Main profile", "Sports Hub", "Skip for now")


def label_table(dict_dir):
    """{text on screen in lower case: English} for the words this script looks for, from the build's dictionaries."""
    table = safeset.labels_table(dict_dir)
    rows = list(safeset.read_rows(dict_dir))
    wanted = {w.lower(): w for w in EXTRA}
    keys = {c[0]: wanted[c[1].lower()] for name, c in rows
            if len(c) >= 2 and (len(c) >= 3 or name.startswith("DictEn")) and c[1].lower() in wanted}
    for _, c in rows:
        if c[0] in keys:
            for cell in c:
                if cell:
                    table[cell.lower()] = keys[c[0]]
    for w in EXTRA:
        table[w.lower()] = w
    return table


# ---- looking at the screen ----

def content_labels(w, nodes):
    return [w.en(n.label) for n in nodes if n.label and not w.in_menu(n)]


def loading(w, nodes):
    return any(safeset.LOADING.search(w.en(n.label)) for n in nodes if n.label)


def wait_content(w, seconds=90, stable=False, unlike=None):
    """Waits until the screen shows content and says nothing about loading. Returns the time it was first seen.
    [stable]: two readings in a row with the same texts. [unlike]: the texts must differ from these."""
    end = time.time() + seconds * w.tv.slow
    last, seen = None, None
    while time.time() < end:
        began = time.time()
        nodes = w.nodes()
        labels = sorted(content_labels(w, nodes))
        ready = len(labels) >= 3 and not loading(w, nodes) and labels != unlike
        if ready:
            at = (began + time.time()) / 2      # the screen was read somewhere in between
            if not stable:
                return at
            if labels == last:
                return seen
            last, seen = labels, at
        else:
            last = None
        time.sleep(0.3)
    raise e2e.Fail("no content after %d s" % seconds)


# ---- numbers from the stick ----

def parse_gfx(text):
    got = {}
    for key, rx in (("frames", r"Total frames rendered: (\d+)"), ("janky", r"Janky frames: \d+ \(([\d.]+)%"),
                    ("p90", r"90th percentile: (\d+)ms")):
        m = re.search(rx, text)
        if m:
            got[key] = float(m.group(1))
    m = re.search(r"HISTOGRAM:(.*)", text)
    if m:
        got["stalls"] = float(sum(int(n) for ms, n in re.findall(r"(\d+)ms=(\d+)", m.group(1)) if int(ms) >= 100))
    return got


def parse_uptime(text):
    """Seconds between the two readings of /proc/uptime in one line of output."""
    n = [float(x) for x in re.findall(r"\d+\.\d+", text)]
    return round(n[2] - n[0], 2) if len(n) >= 4 else None


def key_burst(w, keys):
    """Sends [keys] in one go, as fast as the app takes them: seconds on the stick's own clock and the frames drawn."""
    tv = w.tv
    codes = " ".join(str({"DPAD_UP": 19, "DPAD_DOWN": 20, "DPAD_LEFT": 21, "DPAD_RIGHT": 22}[k]) for k, n in keys for _ in range(n))
    before = [(n.label, n.focused, n.box) for n in w.nodes()]
    tv.sh("dumpsys gfxinfo %s reset" % tv.pkg)
    seconds = parse_uptime(tv.sh("a=$(cat /proc/uptime); input keyevent %s; b=$(cat /proc/uptime); echo $a $b" % codes, timeout=120))
    time.sleep(1)
    got = parse_gfx(tv.sh("dumpsys gfxinfo " + tv.pkg))
    if seconds is None or not got.get("frames"):
        raise e2e.Fail("no frames or no time for the key presses")
    if before == [(n.label, n.focused, n.box) for n in w.nodes()] and got["frames"] < len(codes.split()):
        raise safeset.NotHere("the keys did not move anything")
    got["keys"] = seconds
    return got


def memory_mb(tv):
    m = re.search(r"TOTAL(?: PSS:)?\s+(\d+)", tv.sh("dumpsys meminfo " + tv.pkg))
    return float(round(int(m.group(1)) / 1024)) if m else None


def cpu_ticks(tv):
    """CPU time the app has used, in 1/100 s, or None."""
    pid = tv.pid()
    cells = tv.sh("cat /proc/%s/stat" % pid).rsplit(")", 1)[-1].split() if pid else []
    return int(cells[11]) + int(cells[12]) if len(cells) > 12 else None


def wait_quiet(tv, minutes=20):
    """Waits until the app has stopped working on the new playlist (under 15 % of one core for half a minute)."""
    end, calm, last = time.time() + minutes * 60, 0, cpu_ticks(tv)
    if last is None:
        time.sleep(300)
        return
    while time.time() < end and calm < 3:
        time.sleep(10)
        now = cpu_ticks(tv)
        if now is None:
            break
        calm = calm + 1 if now - last < 150 else 0
        last = now


# ---- the playlist ----

def login_values(playlist):
    """Every part of the login that must never be written down."""
    if not playlist:
        return []
    u = urllib.parse.urlsplit(playlist)
    values = [playlist, urllib.parse.quote(playlist, safe=""), u.netloc, u.hostname or "", u.username or "", u.password or ""]
    values += [v for k, v in urllib.parse.parse_qsl(u.query) if v.lower() not in ("m3u_plus", "m3u", "ts", "m3u8", "hls")]
    values += [p for p in u.path.split("/") if len(p) >= 4 and not re.search(r"\.(php|m3u8?)$|^(live|playlist)$", p)]
    return sorted({v for v in values if len(v) >= 3}, key=len, reverse=True)


def scrub(text, secrets):
    for v in secrets:
        text = re.sub(re.escape(v), "<login>", text, flags=re.I)
    return safeset.redact(text)


def send_playlist(tv, code, playlist):
    """The app's own phone page, reached through adb. The login is in no command line."""
    data = urllib.parse.urlencode({"code": code, "url": playlist}).encode()
    for port in range(8765, 8769):    # the app takes the next free port
        tv.adb("forward", "tcp:18765", "tcp:%d" % port)
        try:
            with urllib.request.urlopen("http://127.0.0.1:18765/send", data, timeout=30) as r:
                if r.status == 200:
                    return
        except OSError:
            continue
        finally:
            tv.adb("forward", "--remove", "tcp:18765")
    raise Stop("The playlist could not be sent to the app's phone page. Run again with --manual-playlist.")


def add_playlist(w, playlist, app, minutes=45):
    """From a fresh install to Home with everything loaded. Returns True when the content choice was shown."""
    tv = w.tv
    tv.deadline = None
    tv.launch()
    code = tv.wait(r"^\d{4}$", 120).text
    if playlist:
        send_playlist(tv, code, playlist)
    else:
        say("ACTION: add the playlist on the TV screen now with your phone (scan the QR code, send it, then do nothing "
            "else on the phone). This is the '%s' build. Waiting up to %d minutes." % (SIDES[app], minutes))
    end, chose, homes = time.time() + minutes * 60, False, 0
    while homes < 2:
        if time.time() > end:
            raise Stop("No Home page %d minutes after adding the playlist ('%s' build)." % (minutes, SIDES[app]))
        nodes = w.nodes()
        # A tap, not OK: an OK too many would press "Load" on the next page, which keeps only a part
        button = next((n for name in ("Choose on the TV", "Load everything", "Start watching", "Skip for now", "Later", "Main profile")
                       for n in nodes if w.en(n.label) == name), None)
        if button:
            chose = chose or w.en(button.label) == "Load everything"
            tv.sh("input tap %d %d" % button.center)
            homes = 0
        elif any(w.in_menu(n) for n in nodes) and not loading(w, nodes):
            homes += 1
        else:
            homes = 0
        time.sleep(3 if not homes else 10)
    say("  playlist is in, waiting until the app is quiet")
    wait_quiet(tv)
    return chose


def settle_install(tv):
    """Both builds get the same ahead-of-time compilation, so a difference is not an accident of Android's timing."""
    tv.stop()
    return "Success" in tv.sh("cmd package compile -m speed-profile -f %s" % tv.pkg, timeout=900)


# ---- one round ----

def fresh(w, pause=8):
    tv = w.tv
    tv.stop()
    time.sleep(3)
    tv.launch()
    wait_content(w, 120)
    time.sleep(pause * tv.slow)


def open_screen(w, names, **wait):
    """Seconds from the OK on a menu entry until the page shows content."""
    at, real_ok, real_settle = [], w.ok_menu, w.settle
    w.ok_menu = lambda name: (at.append(time.time()), real_ok(name))
    w.settle, w.ok_pause = (lambda *a: None), 0
    try:
        for i, name in enumerate(names):
            try:
                w.menu(name)
                break
            except safeset.NotHere:
                if i == len(names) - 1:
                    raise
        return round(wait_content(w, **wait) - at[-1], 1)
    finally:
        w.ok_menu, w.settle, w.ok_pause = real_ok, real_settle, 1.5


BURST = [("DPAD_DOWN", 6), ("DPAD_RIGHT", 6), ("DPAD_LEFT", 6), ("DPAD_UP", 6)]


def m_cold(w):
    return {"cold": [safeset.cold_start(w.tv), safeset.cold_start(w.tv)]}


def m_restart(w):
    tv = w.tv
    tv.stop()
    time.sleep(3)
    t0 = time.time()
    tv.launch()
    content = round(wait_content(w, 120) - t0, 1)
    try:
        got = key_burst(w, BURST)      # at once, while the app may still be working
    except (e2e.Fail, safeset.NotHere):
        return {"content": content}
    return {"content": content, "restart_keys": got["keys"], "restart_janky": got.get("janky"), "restart_stalls": got.get("stalls")}


def m_return(w):
    fresh(w)
    w.key("HOME", pause=6)
    m = re.search(r"TotalTime: (\d+)", w.tv.launch())
    return {"return": float(m.group(1)) if m else None}


def m_home(w):
    fresh(w)
    got = key_burst(w, BURST)
    return {"home_keys": got["keys"], "home_janky": got.get("janky")}


def m_live(w):
    fresh(w)
    w.menu("Live TV")
    w.into_content()
    w.down_to_card(live=True)
    got = key_burst(w, [("DPAD_DOWN", 30), ("DPAD_UP", 10)])
    return {"live_keys": got["keys"], "live_janky": got.get("janky"), "live_p90": got.get("p90"),
            "live_stalls": got.get("stalls"), "memory": memory_mb(w.tv)}


def m_library(page, key):
    def f(w):
        fresh(w)
        w.menu(page)
        w.into_content()
        got = key_burst(w, [("DPAD_DOWN", 12), ("DPAD_RIGHT", 6), ("DPAD_LEFT", 6), ("DPAD_UP", 12)])
        return {key + "_keys": got["keys"], key + "_janky": got.get("janky")}
    return f


def m_screens(w):
    """Every screen from a fresh Home: from the Live TV page the menu was not found again on the stick. One screen that
    fails does not take the others with it."""
    got, why = {}, []
    for key, first, name in (("open_live", None, "Live TV"), ("open_movies", None, "Movies"), ("open_series", None, "Series"),
                             ("open_epg", None, "EPG"), ("open_home", "Movies", "Home")):
        w.tv.limit(120)
        try:
            fresh(w)
            if first:
                open_screen(w, [first])
            got[key] = open_screen(w, [name])
        except (e2e.Fail, safeset.NotHere) as e:
            why.append("%s: %s" % (name, e))
    if why:
        got["why"] = "; ".join(why)
    return got


def m_search(w):
    fresh(w)
    # Search is hidden in the side menu by default; the field at the top of Home is how a viewer gets there
    field = w.has("Search...")
    if not field:
        raise safeset.NotHere("the search field at the top of Home was not found")
    w.tv.sh("input tap %d %d" % field.center)
    time.sleep(1)
    wait_content(w, stable=True)
    keys = w.nodes()
    before = sorted(content_labels(w, keys))
    for letter in "an":
        n = next((n for n in keys if n.text.lower() == letter), None)
        if not n:
            raise safeset.NotHere("the search keyboard was not found")
        w.tv.sh("input tap %d %d" % n.center)
    typed = time.time()
    return {"search": round(wait_content(w, stable=True, unlike=before) - typed, 1)}


def m_sports(w):
    fresh(w)
    return {"sports": open_screen(w, ["Sports", "Sports Hub"], seconds=90)}


def m_channel(w):
    fresh(w)
    return {"channel": speed.live_start(w)}


def m_movie(w):
    fresh(w)
    return {"movie": speed.movie_start(w)}


STEPS = [("cold start", m_cold, ["cold"]),
         ("start and first key presses", m_restart, ["content", "restart_keys", "restart_janky", "restart_stalls"]),
         ("return from the launcher", m_return, ["return"]),
         ("Home", m_home, ["home_keys", "home_janky"]),
         ("channel list", m_live, ["live_keys", "live_janky", "live_p90", "live_stalls", "memory"]),
         ("Movies", m_library("Movies", "movies"), ["movies_keys", "movies_janky"]),
         ("Series", m_library("Series", "series"), ["series_keys", "series_janky"]),
         ("switching screens", m_screens, ["open_live", "open_movies", "open_series", "open_epg", "open_home"]),
         ("search", m_search, ["search"]),
         ("Sports Hub", m_sports, ["sports"]),
         ("channel start", m_channel, ["channel"]),
         ("movie start", m_movie, ["movie"])]


def add(state, metric, app, value):
    for v in value if isinstance(value, list) else [value]:
        if v is not None:
            state["data"].setdefault(metric, {}).setdefault(app, []).append(v)


def one_round(w, app, state, log, secrets):
    tv = w.tv
    stop_all(tv)
    for title, f, metrics in STEPS:
        tv.deadline, tv.system_dialogs = None, []
        tv.limit(300)
        tv.adb("logcat", "-c")
        got = {}
        try:
            got = f(w)
        except e2e.DeviceGone:
            raise
        except (e2e.Fail, safeset.NotHere, subprocess.TimeoutExpired, OSError) as e:
            log("%s (%s): %s" % (title, SIDES[app], scrub(str(e), secrets)))
            say("  %s: not measured this time (%s)" % (title, type(e).__name__))
        finally:
            tv.deadline = None
        if got.get("why"):
            log("%s (%s): %s" % (title, SIDES[app], scrub(got["why"], secrets)))
        for metric in metrics:
            values = got.get(metric)
            if values is None or values == [None, None]:
                state["missed"].setdefault(metric, {}).setdefault(app, 0)
                state["missed"][metric][app] += 1
            else:
                add(state, metric, app, values)
        if safeset.crash_log(tv) or tv.system_dialogs:
            state["crashes"][app] = state["crashes"].get(app, 0) + 1
            say("  CRASH or 'not responding' in the '%s' build during: %s" % (SIDES[app], title))
    stop_all(tv)


# ---- the run ----

def schedule(mode, rounds=ROUNDS):
    """[(slot id, app)] in the order they are measured."""
    if mode == "side by side":
        return [("r%d-%s" % (r, a), a) for r in range(1, rounds + 1) for a in (("A", "B") if r % 2 else ("B", "A"))]
    return [("b%d-r%d-%s" % (b, r, a), a) for b, a in enumerate("ABAB") for r in range(1, BLOCK_ROUNDS + 1)]


def prepare_app(walkers, app, apk, playlist, state, save):
    """Fresh install, playlist, same compilation. False: no room on the stick."""
    w = walkers[app]
    tv = w.tv
    tv.use(app)
    stop_all(tv)
    say("Installing the '%s' build" % SIDES[app])
    if not install(tv, app, apk):
        return False
    say("Adding the playlist to the '%s' build (not measured)" % SIDES[app])
    state["choice"][app] = add_playlist(w, playlist, app)
    state["compiled"][app] = settle_install(tv)
    fresh(w, pause=20)      # the first start after installing does work that later starts do not
    tv.stop()
    state["ready"] = app
    save()
    return True


def set_up(walkers, apks, playlist, state, save):
    """Decides between "side by side" and "one at a time" by the free space."""
    tv = walkers["A"].tv
    for app in "AB":
        uninstall(tv, app)
    free = free_mb(tv)
    say("Free space on the stick: %d MB" % free)
    if free < NEED_ONE_MB:
        raise Stop("Only %d MB are free on the stick; at least %d MB are needed for one test install with a large "
                   "playlist. Free some space on the stick and start again." % (free, NEED_ONE_MB))
    state["free_mb"] = free
    if not prepare_app(walkers, "A", apks["A"], playlist, state, save):
        raise Stop("Not even one test install fits on the stick. Free some space and start again.")
    used, left = free - free_mb(tv), free_mb(tv)
    state["mode"] = "side by side"
    if left < used * 1.2 + SPARE_MB or not prepare_app(walkers, "B", apks["B"], playlist, state, save):
        say("Two installs do not fit (%d MB used, %d MB left): measuring one after the other." % (used, left))
        state["mode"], state["block"] = "one at a time", "b0"    # A is already there for the first block
    save()


def measure(walkers, apks, playlist, state, log, secrets, save):
    if not state.get("mode"):
        set_up(walkers, apks, playlist, state, save)
    slots = schedule(state["mode"], state.get("rounds", ROUNDS))
    state["planned"] = len(slots)
    for n, (slot, app) in enumerate(slots, 1):
        if slot in state["done"]:
            continue
        w = walkers[app]
        tv = w.tv
        tv.use(app)
        if state["mode"] == "one at a time":
            block = slot.split("-")[0]
            if state.get("block") != block or not installed(tv, PKGS[app]):
                uninstall(tv, "B" if app == "A" else "A")
                if not prepare_app(walkers, app, apks[app], playlist, state, save):
                    raise Stop("The test install no longer fits on the stick. Free some space and start again.")
                state["block"] = block
        elif not installed(tv, PKGS[app]):
            if not prepare_app(walkers, app, apks[app], playlist, state, save):
                raise Stop("The test install no longer fits on the stick. Free some space and start again.")
        say("Round %d of %d: '%s' build" % (n, len(slots), SIDES[app]))
        walkers[app].tv.mute()
        one_round(w, app, state, log, secrets)
        state["done"].append(slot)
        save()


# ---- the report ----

def median(values):
    s = sorted(values)
    mid = len(s) // 2
    return s[mid] if len(s) % 2 else (s[mid - 1] + s[mid]) / 2


def spread(values):
    """Typical distance from the median."""
    m = median(values)
    return median([abs(v - m) for v in values])


def verdict(a, b, unit, floor):
    if len(a) < 3 or len(b) < 3:
        return "not enough values"
    d = median(b) - median(a)
    if abs(d) <= max(floor, 0.10 * median(a), spread(a) + spread(b)):
        return "no real difference"
    words = ("faster", "slower") if unit in ("ms", "s") else ("better", "worse")
    return "**%s**" % words[0 if d < 0 else 1]


def fmt(v, unit):
    text = "%d" % round(v) if unit in ("ms", "MB") else "%g" % round(v, 1)
    return text + (" " + unit if unit else "")


def report(state):
    data = state["data"]
    rows, detail, tally = [], [], {}
    for ident, title, unit, floor in METRICS:
        got = data.get(ident, {})
        a, b = got.get("A", []), got.get("B", [])
        if not a and not b:
            rows.append("| %s | – | – | not measured |" % title)
            continue
        word = verdict(a, b, unit, floor)
        tally[word.strip("*")] = tally.get(word.strip("*"), 0) + 1
        rows.append("| %s | %s | %s | %s |" % (title, fmt(median(a), unit) if a else "–", fmt(median(b), unit) if b else "–", word))
        ranges = ["%s – %s (%d)" % (fmt(min(v), unit), fmt(max(v), unit), len(v)) if v else "–" for v in (a, b)]
        missed = state["missed"].get(ident, {})
        detail.append("| %s | %s | %s | %d / %d |" % (title, ranges[0], ranges[1], missed.get("A", 0), missed.get("B", 0)))
    done, planned = len(state["done"]), state.get("planned", 0)
    summary = ", ".join("%d %s" % (n, w) for w, n in sorted(tally.items(), key=lambda t: -t[1])) or "nothing measured"
    lines = ["# Speed comparison %s" % state["date"], "",
             "Before = the app users have (main `%s`). After = all audit changes (`%s`)." % (state["shas"]["A"], state["shas"]["B"]),
             "", "**Result:** %s." % summary]
    if done < planned:
        lines.append("**Incomplete:** %d of %d rounds." % (done, planned))
    for word, head in ((("faster", "better"), "Noticeably better"), (("slower", "worse"), "Noticeably worse")):
        named = [m[1] for m in METRICS if verdict(data.get(m[0], {}).get("A", []), data.get(m[0], {}).get("B", []),
                                                  m[2], m[3]).strip("*") in word]
        lines += ["", "%s with the new version: %s." % (head, "; ".join(named) or "nothing")]
    lines += ["", "Crashes or 'not responding': before %d, after %d." % (state["crashes"].get("A", 0), state["crashes"].get("B", 0)), "",
              "| What you notice | Before | After | Verdict |", "|---|---|---|---|"] + rows + [
              "", "Median of the rounds; lower is better everywhere. A difference counts only when it is larger than 10 %,",
              "than the normal scatter of the values and than the smallest step a person notices.", "",
              "## Scatter", "", "| What | Before: lowest – highest (values) | After | Missed before / after |", "|---|---|---|---|"] + detail + [
              "", "## How it was measured", "",
              "- %s, Android %s. Installs: %s. Measured rounds, both builds together: %d." % (state["device"].get("model", "?"), state["device"].get("android", "?"),
                                                              state.get("mode", "?"), done),
              "- Both builds: release type (R8), same signing key, same secrets, fresh install, one playlist, all content.",
              "- 'Load everything' was pressed in the content choice: before %s, after %s." % tuple(
                  "yes" if state["choice"].get(a) else "no (not asked)" for a in "AB"),
              "- Same ahead-of-time compilation forced for both: before %s, after %s." % tuple(
                  "yes" if state["compiled"].get(a) else "no" for a in "AB"),
              "- Measured from outside with adb. Times read from the screen ('open', 'content', 'search', 'OK until sound')",
              "  are coarse, to about 1 to 3 seconds. 'Key presses take' and the start times are precise.",
              "- Sound starts and the Sports Hub also depend on the provider and the network at that moment.",
              "- Not measured: importing the playlist, rewind, recording, downloads, the phone page.", ""]
    return "\n".join(lines)


def leaks(text, secrets):
    """Why [text] must not be published; [] when it may."""
    found = []
    for name, rx in (("a web address", r"(?i)://|\bwww\."), ("an IP address", r"\b\d{1,3}(\.\d{1,3}){3}\b"),
                     ("a MAC address", r"(?i)\b([0-9a-f]{2}:){5}[0-9a-f]{2}\b"), ("a mail address", r"[\w.+-]+@[\w-]+\.\w+"),
                     ("a host name", r"(?i)\b[a-z0-9-]+\.(com|net|org|tv|io|de|me|xyz|info|cc|to|uk|fr|it|nl|tr|eu|live|top|online|pro|site)\b")):
        if re.search(rx, text):
            found.append(name)
    for v in secrets:
        rx = r"(?<![\w])%s(?![\w])" % re.escape(v)
        if re.search(rx, text, re.I) if len(v) < 6 or v.isdigit() else v.lower() in text.lower():
            found.append("a part of the login")
            break
    return found


# ---- git and the builds ----

def git(cwd, *args, ok=True):
    r = subprocess.run(["git", "-C", cwd, *args], capture_output=True, text=True, stdin=subprocess.DEVNULL)
    if ok and r.returncode != 0:
        raise Stop("git %s failed: %s" % (args[0], r.stderr.strip()[-300:]))
    return r.stdout.strip() if r.returncode == 0 else None


def inject(text, app):
    """build.gradle.kts with the own application id for the release build; nothing else changes."""
    anchor = 'if (hasKeystore) signingConfig = signingConfigs.getByName("release")'
    if text.count(anchor) != 1:
        raise Stop("app/build.gradle.kts does not look as expected; the test id cannot be set.")
    return text.replace(anchor, '%s\n            applicationIdSuffix = ".speed%s"\n            manifestPlaceholders["appLabel"] = "IPVIO speed %s"'
                        % (anchor, app.lower(), app))


def read_properties(path):
    with open(path, encoding="latin-1") as f:
        pairs = [l.strip().split("=", 1) for l in f if "=" in l and not l.lstrip().startswith(("#", "!"))]
    return {k.strip(): v.strip().replace("\\\\", "\\").replace("\\:", ":") for k, v in pairs}


def keystore_text(signing_from):
    """keystore.properties with an absolute store file, so it works from another folder."""
    path = os.path.join(signing_from, "keystore.properties")
    if not os.path.exists(path):
        raise Stop("No keystore.properties in %s. Both builds are signed with your key (docs/RELEASE.md, section 1). "
                   "Pass --signing-from with the folder that has it." % signing_from)
    p = read_properties(path)
    missing = [k for k in ("storeFile", "storePassword", "keyAlias", "keyPassword") if not p.get(k)]
    if missing:
        raise Stop("keystore.properties has no " + ", ".join(missing))
    store = os.path.expanduser(p["storeFile"])
    store = store if os.path.isabs(store) else os.path.join(os.path.abspath(signing_from), store)
    if not os.path.exists(store):
        raise Stop("The key file named in keystore.properties does not exist.")
    p["storeFile"] = store.replace("\\", "/")
    return "".join("%s=%s\n" % (k, v.replace("\\", "\\\\")) for k, v in p.items())


def find_sdk():
    for path in (os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT"),
                 os.path.join(os.environ.get("LOCALAPPDATA", ""), "Android", "Sdk"), os.path.expanduser("~/Android/Sdk")):
        if path and os.path.isdir(path):
            return path
    raise Stop("The Android SDK was not found. Set ANDROID_HOME to its folder.")


def build_env():
    env = dict(os.environ)
    if not env.get("JAVA_HOME"):
        jbr = os.path.join(env.get("ProgramFiles", r"C:\Program Files"), "Android", "Android Studio", "jbr")
        if os.path.isdir(jbr):
            env["JAVA_HOME"] = jbr
    env.pop("IPVIO_PLAYLIST", None)    # the build has no business with the login
    return env


def dict_dir(work, app, sha):
    return os.path.join(work, "dicts-%s-%s" % (app, sha))


def build(app, sha, work, signing_from):
    """The APK of [sha] with the test id of [app]; built once. The build's dictionaries are kept for reading the screen."""
    out = os.path.join(work, "apk", "%s-%s.apk" % (app, sha))
    if os.path.exists(out) and apk_app(out) == app:
        return out
    signing = keystore_text(signing_from)
    tree = os.path.join(work, "src-" + app)
    git(REPO, "worktree", "remove", "--force", tree, ok=False)
    shutil.rmtree(tree, ignore_errors=True)
    git(REPO, "worktree", "prune")
    git(REPO, "worktree", "add", "--force", "--detach", tree, sha)
    shutil.copytree(os.path.join(tree, "app", "src", "main", "java", "com", "ipvio", "stream"), dict_dir(work, app, sha),
                    ignore=lambda d, names: [n for n in names if not n.startswith("Dict")], dirs_exist_ok=True)
    gradle = os.path.join(tree, "app", "build.gradle.kts")
    with open(gradle, encoding="utf-8") as f:
        text = inject(f.read(), app)
    with open(gradle, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    secret_files = []
    try:
        for name in ("secrets.properties", "local.properties"):
            if os.path.exists(os.path.join(signing_from, name)):
                shutil.copyfile(os.path.join(signing_from, name), os.path.join(tree, name))
                secret_files.append(os.path.join(tree, name))
        if not os.path.exists(os.path.join(tree, "local.properties")):
            with open(os.path.join(tree, "local.properties"), "w", encoding="utf-8") as f:
                f.write("sdk.dir=%s\n" % find_sdk().replace("\\", "/"))
        secret_files.append(os.path.join(tree, "keystore.properties"))
        with open(secret_files[-1], "w", encoding="latin-1") as f:
            f.write(signing)
        log = os.path.join(work, "build-%s.log" % app)
        say("Building the '%s' app from %s (log: %s)" % (SIDES[app], sha, log))
        wrapper = [os.path.join(tree, "gradlew.bat")] if os.name == "nt" else ["sh", os.path.join(tree, "gradlew")]
        with open(log, "w", encoding="utf-8") as f:
            r = subprocess.run(wrapper + [":app:assembleRelease", "--no-daemon", "--console=plain"], cwd=tree, stdout=f,
                               stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, env=build_env())
        built = os.path.join(tree, "app", "build", "outputs", "apk", "release", "app-release.apk")
        if r.returncode != 0 or not os.path.exists(built):
            raise Stop("The build of the '%s' app failed or is not signed. See %s" % (SIDES[app], log))
        if apk_app(built) != app:
            raise Stop("The built APK does not carry the test id %s." % PKGS[app])
        os.makedirs(os.path.dirname(out), exist_ok=True)
        shutil.copyfile(built, out)
        return out
    finally:
        for path in secret_files:
            if os.path.exists(path):
                os.remove(path)


def push_report(work, path, date, secrets):
    """Commits the report file on [RESULT_BRANCH] and pushes that branch, nothing else. Returns its path in the branch."""
    with open(path, encoding="utf-8") as f:
        text = f.read()
    why = leaks(text, secrets)
    if why:
        raise Stop("NOT pushed: the report contains %s. It stays on this PC: %s" % (", ".join(why), path))
    git(REPO, "fetch", "origin", "main")
    base = "origin/main"
    if git(REPO, "fetch", "origin", RESULT_BRANCH, ok=False) is not None:
        base = git(REPO, "rev-parse", "FETCH_HEAD")
    tree = os.path.join(work, "results-tree")
    git(REPO, "worktree", "remove", "--force", tree, ok=False)
    shutil.rmtree(tree, ignore_errors=True)
    git(REPO, "worktree", "prune")
    git(REPO, "worktree", "add", "--force", "--detach", tree, base)
    n, name = 1, "docs/testing/speed/%s.md" % date
    while os.path.exists(os.path.join(tree, name)):
        n, name = n + 1, "docs/testing/speed/%s-%d.md" % (date, n + 1)
    os.makedirs(os.path.dirname(os.path.join(tree, name)), exist_ok=True)
    with open(os.path.join(tree, name), "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    git(tree, "add", "--", name)
    git(tree, "commit", "-m", "Speed comparison " + date)
    git(tree, "push", "origin", "HEAD:refs/heads/" + RESULT_BRANCH)
    git(REPO, "worktree", "remove", "--force", tree, ok=False)
    return name


# ---- start ----

class State(dict):
    def __init__(self, path, restart):
        super().__init__(date=time.strftime("%Y-%m-%d"), shas={}, data={}, missed={}, crashes={}, done=[], choice={},
                         compiled={}, device={})
        self.path = path
        if not restart and os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                self.update(json.load(f))

    def save(self):
        with open(self.path + ".tmp", "w", encoding="utf-8") as f:
            json.dump(self, f, indent=1)
        os.replace(self.path + ".tmp", self.path)


def parse_args(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--stick", default="10.0.0.150", help="IP address of the stick")
    ap.add_argument("--signing-from", default=REPO, help="folder with keystore.properties (and secrets.properties, if used)")
    ap.add_argument("--work", default=os.path.join(os.path.expanduser("~"), "ipvio-speed-work"))
    ap.add_argument("--adb", help="adb to use (default: PATH or the Android SDK)")
    ap.add_argument("--manual-playlist", action="store_true", help="you add the playlist on the TV by phone import")
    ap.add_argument("--remove-installed-app", action="store_true",
                    help="uninstall com.ipvio.stream WITH ALL ITS DATA once before the test; cannot be undone")
    ap.add_argument("--rounds", type=int, choices=range(3, 11), metavar="3-10",
                    help="rounds per build when both fit on the stick (default %d)" % ROUNDS)
    ap.add_argument("--build-only", action="store_true", help="build both apps and stop (no stick needed)")
    ap.add_argument("--restart", action="store_true", help="forget an earlier, unfinished run")
    ap.add_argument("--keep", action="store_true", help="leave the two test apps on the stick at the end")
    ap.add_argument("--no-push", action="store_true")
    ap.add_argument("--push-only", action="store_true", help="push the report of the finished run again")
    return ap.parse_args(argv)


def main(argv=None):
    o = parse_args(argv)
    os.makedirs(o.work, exist_ok=True)
    playlist = os.environ.pop("IPVIO_PLAYLIST", "").strip()
    secrets = login_values(playlist)
    state = State(os.path.join(o.work, "state.json"), o.restart)
    report_path = os.path.join(o.work, "report.md")

    def log(text):
        with open(os.path.join(o.work, "details.log"), "a", encoding="utf-8") as f:
            f.write(time.strftime("%H:%M:%S ") + scrub(text, secrets) + "\n")

    if o.rounds:
        state["rounds"] = o.rounds
    if o.push_only:
        name = push_report(o.work, report_path, state["date"], secrets)
        say("Pushed: branch %s, file %s" % (RESULT_BRANCH, name))
        return 0
    if not (o.build_only or o.manual_playlist):
        if not playlist:
            raise Stop("No playlist. Set the environment variable IPVIO_PLAYLIST (the M3U or Xtream link) for this one "
                       "command, or pass --manual-playlist and add it on the TV.")
        if not re.match(r"https?://\S+$", playlist):
            raise Stop("IPVIO_PLAYLIST is not a link that starts with http:// or https://.")

    if not state["shas"]:
        say("Fetching both versions from GitHub")
        git(REPO, "fetch", "origin", "main:refs/remotes/origin/main")
        git(REPO, "fetch", "origin", "claude/amazing-hamilton-vmsji1:refs/remotes/origin/claude/amazing-hamilton-vmsji1")
        state["shas"] = {a: git(REPO, "rev-parse", "--short=10", ref) for a, ref in REFS.items()}
        state.save()
    apks = {a: build(a, state["shas"][a], o.work, o.signing_from) for a in "AB"}
    if o.build_only:
        say("Both apps are built: %s" % ", ".join(apks.values()))
        return 0

    e2e.ADB = o.adb or shutil.which("adb") or os.path.join(find_sdk(), "platform-tools", "adb.exe" if os.name == "nt" else "adb")
    serial = o.stick if ":" in o.stick else o.stick + ":5555"
    tv = Stick(serial, o.work)
    dev = full_test.Device(tv, serial, o.work)
    dev.reverse = False
    tv.on_lost = dev.reconnect
    tv.mute = lambda: dev.volume("--set 0")
    walkers = {}
    for app in "AB":
        walkers[app] = safeset.Walk(tv, label_table(dict_dir(o.work, app, state["shas"][app])))
    dev.connect(minutes=10)
    try:
        dev.prepare()
        if not re.search(r"volume is 0\b", dev.volume("--get")):
            say("The stick's volume could not be checked or set to 0. Mute the TV now and leave it muted.")
        sdk = tv.sh("getprop ro.build.version.sdk").strip()
        tv.by_picture = sdk.isdigit() and int(sdk) < 26
        state["device"] = {"model": tv.sh("getprop ro.product.model").strip(), "android": tv.sh("getprop ro.build.version.release").strip()}
        size = re.findall(r"(\d+)x(\d+)", tv.sh("wm size"))
        for w in walkers.values():
            w.size = tuple(int(x) for x in size[-1]) if size else (1920, 1080)
        if o.remove_installed_app:      # after both builds exist, before the free space is judged
            remove_installed_app(tv, state, state.save)
        try:
            measure(walkers, apks, "" if o.manual_playlist else playlist, state, log, secrets, state.save)
        except e2e.Fail as e:
            log("stopped: %s" % e)
            raise
        finally:
            if state["done"]:
                with open(report_path, "w", encoding="utf-8", newline="\n") as f:
                    f.write(report(state))
                say("Report: " + report_path)
        stop_all(tv)
        if not o.keep:
            for app in "AB":
                uninstall(tv, app)
            say("The two test apps (and the playlist in them) are removed from the stick.")
    finally:
        try:
            stop_all(tv)
            dev.restore()    # volume and screen settings as before
        except (e2e.Fail, e2e.DeviceGone, OSError):
            say("The stick could not be reached to put the volume and screen settings back. Run again when it is on.")
    if not o.no_push:
        name = push_report(o.work, report_path, state["date"], secrets)
        os.replace(state.path, state.path + ".done")      # the next start is a new measurement
        say("DONE. On the phone: GitHub, repository IPVIO-Stream, branch %s, file %s" % (RESULT_BRANCH, name))
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main())
    except Stop as e:
        say("STOPPED: %s" % e)
        sys.exit(2)
    except e2e.DeviceGone as e:
        say("STOPPED: the connection to the stick was lost (%s). Start the same command again; it goes on where it was." % e)
        sys.exit(3)
    except e2e.Fail as e:
        say("STOPPED: a setup step failed. Details in details.log; start again to go on.")
        sys.exit(4)
