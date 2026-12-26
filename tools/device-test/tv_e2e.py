#!/usr/bin/env python3
"""End-to-end test of IPVIO Stream on an Android TV emulator or a TV, against the mock provider.

It installs the debug build, adds the mock playlist through the app's phone page (as a user does), then drives the app
with the remote's keys and checks what is on screen, what plays and what the provider was asked. Needs python3, adb and
ffmpeg (for the mock's videos); no Python packages.

  python3 tools/device-test/tv_e2e.py --device emulator-5556 --apk app/build/outputs/apk/debug/app-debug.apk
  python3 tools/device-test/tv_e2e.py --device emulator-5556 --only P2,P3     # some scenarios, app as it is installed
  python3 tools/device-test/tv_e2e.py --list

SAFETY: a run CLEARS THE DATA of the test build (com.ipvio.stream.test). On anything that is not an emulator it therefore
stops unless --wipe-test-app is given. The normal app is never touched, only stopped if it runs (one player at a time).
Media volume is set to 0 for the run and put back afterwards.

Result: a table, <out>/results.json, and a screenshot per scenario. Exit code 0 = nothing failed.

The unattended comparison of two builds on a Fire TV stick (T-611) is full/full_test.py; it uses the classes of this file.
"""
import argparse, json, os, re, shutil, signal, socket, subprocess, sys, time, urllib.parse, urllib.request
import xml.etree.ElementTree as ET

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MOCK = os.path.join(ROOT, "docs", "testing", "mock")
PKG = "com.ipvio.stream.test"
ACTIVITY = PKG + "/com.ipvio.stream.MainActivity"
SCENARIOS = []
# Provider settings that stay on while a source is tested
PROFILES = {"portal": {"profile": "replica", "replica_search": True, "replica_plant": ["Crimson Skye", "Velvet Quarry"],
                       "replica_front": ["Crimson Skies", "Crimson Skyline", "Crimson Sky"], "replica_max_total": 400}}


class Fail(Exception):
    pass


class Skip(Exception):
    pass


class Missing(Exception):
    """A page or button that this build does not have: "not available", not a failure, on the old build."""


class DeviceGone(Exception):
    """adb lost the device and could not get it back; not a test result."""


ADB = os.environ.get("IPVIO_ADB") or "adb"
# Lines of adb's own errors that mean the connection is gone, not that the command failed on the device
LOST = re.compile(rb"device offline|device '[^']*' not found|no devices/emulators|error: closed|connection reset|protocol fault|device still authorizing|cannot connect")
HOME_LABELS = r"^Recently added|^Continue watching|^Live now|^Watch now$"


def scenario(ident, title, source="xtream"):
    def add(f):
        SCENARIOS.append((ident, title, source, f))
        return f
    return add


def check(ok, why):
    if not ok:
        raise Fail(why)


class Mock:
    """The mock provider in its own state folder, so a mock you run by hand keeps its settings."""

    def __init__(self, state, port, media=None):
        self.port, self.state = port, os.path.join(state, "e2e")
        self.log = os.path.join(self.state, "server.log")
        self.proc = None
        # no links: Windows needs extra rights for them (T-611)
        self.media = media or os.path.join(state, "media")
        os.makedirs(self.media, exist_ok=True)
        os.makedirs(self.state, exist_ok=True)
        snap, own = os.path.join(state, "portal_snapshot.json"), os.path.join(self.state, "portal_snapshot.json")
        if os.path.exists(snap) and not os.path.exists(own):
            shutil.copyfile(snap, own)
        self.base = {}
        self.fault()

    def big_portal(self):
        """The shape of a real portal; its snapshot is made by portal_snapshot.py and never in the repository."""
        return os.path.exists(os.path.join(self.state, "portal_snapshot.json"))

    def fault(self, **cfg):
        """Sets the provider's faults on top of [base]; no argument = everything works."""
        cfg = {**self.base, **cfg}
        tmp = os.path.join(self.state, "config.json.tmp")
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(cfg, f)
        for attempt in range(50):
            try:
                os.replace(tmp, os.path.join(self.state, "config.json"))
                return
            except PermissionError:   # Windows: the mock is reading the old file right now
                if attempt == 49:
                    raise
                time.sleep(0.1)

    def start(self):
        with socket.socket() as s:
            if s.connect_ex(("127.0.0.1", self.port)) == 0:
                sys.exit("port %d is in use; choose another with --port" % self.port)
        self.out = open(self.log, "a", encoding="utf-8")
        start = os.path.getsize(self.log)
        env = dict(os.environ, PYTHONIOENCODING="utf-8:replace", PYTHONUTF8="1")
        self.proc = subprocess.Popen([sys.executable, "-u", os.path.join(MOCK, "mock_iptv.py"), "--port", str(self.port),
                                      "--state", self.state, "--media", self.media], stdout=self.out, stderr=subprocess.STDOUT, env=env)
        for _ in range(900):
            if self.proc.poll() is not None:
                sys.exit("the mock provider did not start, see " + self.log)
            if "mock IPTV on port" in self.since(start):
                return
            time.sleep(1)
        sys.exit("the mock provider did not start within 5 minutes, see " + self.log)

    def stop(self):
        if self.proc:
            self.proc.terminate()
            try:
                self.proc.wait(10)
            except subprocess.TimeoutExpired:
                self.proc.kill()
            self.proc = None
            self.out.close()

    def mark(self):
        return os.path.getsize(self.log)

    def since(self, mark):
        with open(self.log, "rb") as f:
            f.seek(mark)
            return f.read().decode("utf-8", "replace")


class Node:
    def __init__(self, e):
        a = e.attrib
        self.text = a.get("text") or ""
        self.desc = a.get("content-desc") or ""
        self.focused = a.get("focused") == "true"
        self.box = tuple(int(x) for x in re.findall(r"\d+", a.get("bounds", "[0,0][0,0]")))
        self.label = self.text or self.desc
        self.inner = [x.attrib.get("text") or x.attrib.get("content-desc") for x in e.iter()
                      if x.attrib.get("text") or x.attrib.get("content-desc")]

    @property
    def center(self):
        x1, y1, x2, y2 = self.box
        return (x1 + x2) // 2, (y1 + y2) // 2


class Tv:
    def __init__(self, serial, out, host):
        self.serial, self.out, self.host = serial, out, host
        self.deadline = None      # no adb call starts after this time (time limit of a step)
        self.slow = 1.0           # the time limits grow with this on a slow device
        self.on_lost = None       # reconnects; raises DeviceGone when it cannot
        self.system_dialogs = []  # "app isn't responding" and the like that were closed
        # Android below 8 (Fire OS 6) lists no players in "dumpsys audio": then "plays" means the picture moves
        self.by_picture = bool(os.environ.get("IPVIO_BY_PICTURE"))

    def adb(self, *args, timeout=60, binary=False, retry=True):
        if self.deadline and time.time() > self.deadline:
            raise Fail("time limit of this step reached")
        hung = False
        try:
            r = subprocess.run([ADB, "-s", self.serial, *args], capture_output=True, timeout=timeout, stdin=subprocess.DEVNULL)
            lost = r.returncode != 0 and bool(LOST.search(r.stderr))
        except subprocess.TimeoutExpired:
            hung, lost = True, not self.alive()
        if lost and retry and self.on_lost:
            self.on_lost()
            return self.adb(*args, timeout=timeout, binary=binary, retry=False)
        if lost:
            raise DeviceGone("adb lost the device")
        if hung:
            raise Fail("adb did not answer in %d s: %s" % (timeout, " ".join(args)[:80]))
        return r.stdout if binary else r.stdout.decode("utf-8", "replace")

    def limit(self, seconds):
        """From now on the current step has [seconds] (more on a slow device)."""
        self.deadline = time.time() + seconds * self.slow

    def alive(self):
        try:
            r = subprocess.run([ADB, "-s", self.serial, "shell", "echo alive"], capture_output=True, timeout=20, stdin=subprocess.DEVNULL)
            return b"alive" in r.stdout
        except subprocess.TimeoutExpired:
            return False

    def sh(self, cmd, timeout=60):
        return self.adb("shell", cmd, timeout=timeout)

    # -- screen
    def dump(self):
        """The screen as XML, or "". Some Fire OS versions cannot write to the terminal: then through a file."""
        raw = self.adb("exec-out", "uiautomator", "dump", "/dev/tty", timeout=45)
        if "</hierarchy>" not in raw:
            f = "/data/local/tmp/ipvio_ui.xml"
            raw = self.adb("exec-out", "rm -f %s; uiautomator dump %s >/dev/null 2>&1; cat %s 2>/dev/null" % (f, f, f), timeout=45)
        return raw

    def nodes(self):
        for _ in range(6):
            try:
                raw = self.dump()
            except Fail:   # it can hang while something moves all the time: end the hung reader and try again
                if self.deadline and time.time() > self.deadline:
                    raise
                self.sh("pkill -f uiautomator")
                continue
            i, j = raw.find("<?xml"), raw.rfind("</hierarchy>")
            if i >= 0 and j > 0:
                try:
                    nodes = [Node(e) for e in ET.fromstring(raw[i:j + 12].encode("utf-8")).iter("node")]
                except ET.ParseError:
                    nodes = None
                if nodes is not None:
                    if not self.close_system_dialog(nodes):
                        return nodes
            time.sleep(0.8)
        raise Fail("the screen could not be read")

    def close_system_dialog(self, nodes):
        """"App isn't responding" or "keeps stopping": noted and closed, so the run goes on."""
        title = next((n.text for n in nodes if re.search(r"isn't responding|keeps stopping|has stopped|reagiert nicht|wurde beendet|wird wiederholt beendet", n.text)), None)
        if not title:
            return False
        self.system_dialogs.append(title)
        button = next((n for n in nodes if re.search(r"^(Close app|Close|OK|App schließen|Schließen)$", n.text)), None)
        if button:
            self.sh("input tap %d %d" % button.center)
        else:
            self.key("BACK")
        time.sleep(1)
        return True

    def labels(self):
        return [n.label for n in self.nodes() if n.label]

    def find(self, pattern, nodes=None):
        rx = re.compile(pattern)
        return next((n for n in (nodes or self.nodes()) if rx.search(n.text) or rx.search(n.desc)), None)

    def wait(self, pattern, seconds=20, why=None):
        end = time.time() + seconds
        while True:
            n = self.find(pattern)
            if n:
                return n
            if time.time() > end:
                raise Fail(why or "not on screen after %d s: %s (screen: %s)" % (seconds, pattern, " | ".join(self.labels())[:300]))
            time.sleep(0.7)

    def gone(self, pattern, seconds=20):
        end = time.time() + seconds
        while self.find(pattern):
            check(time.time() < end, "still on screen after %d s: %s" % (seconds, pattern))
            time.sleep(0.7)

    def focused(self, nodes=None):
        """The focused element (the smallest one, containers can be focused too) or None."""
        f = [n for n in (nodes or self.nodes()) if n.focused]
        return min(f, key=lambda n: (n.box[2] - n.box[0]) * (n.box[3] - n.box[1])) if f else None

    def focus(self):
        """Labels inside the focused element."""
        n = self.focused()
        return n.inner if n else []

    def reach(self, pattern, key="DPAD_DOWN", presses=12):
        """Presses [key] until the text is on screen."""
        for _ in range(presses):
            n = self.find(pattern)
            if n:
                return n
            self.key(key, pause=1.2)
        raise Fail("not reached with %d x %s: %s" % (presses, key, pattern))

    def shot(self, name):
        p = os.path.join(self.out, name + ".png")
        with open(p, "wb") as f:
            f.write(self.adb("exec-out", "screencap", "-p", binary=True))
        return p

    def select(self, pattern, presses=40, ok=True, seconds=15, index=0):
        """Moves the focus to the element with [pattern] with the remote's keys and presses OK. A tap is the fall-back.
        [index]: which of several matches, in reading order (-1 = the last one)."""
        rx = re.compile(pattern)
        self.wait(pattern, seconds)
        last, turn = None, False
        for _ in range(presses):
            nodes = self.nodes()
            hits = [n for n in nodes if rx.search(n.text) or rx.search(n.desc)]
            t = hits[max(-len(hits), min(index, len(hits) - 1))] if hits else None
            focused = [n for n in nodes if n.focused]
            f = min(focused, key=lambda n: (n.box[2] - n.box[0]) * (n.box[3] - n.box[1])) if focused else None
            if not t:
                self.key("DPAD_DOWN")
                continue
            x, y = t.center
            if f and f.box[0] <= x <= f.box[2] and f.box[1] <= y <= f.box[3] and (f.box[3] - f.box[1]) < 500:
                if ok:
                    self.key("DPAD_CENTER", pause=1.2)
                return t
            if not f:
                self.key("DPAD_DOWN")
                continue
            vertical = "DPAD_DOWN" if y > f.box[3] else "DPAD_UP" if y < f.box[1] else None
            horizontal = "DPAD_RIGHT" if x > f.box[2] else "DPAD_LEFT" if x < f.box[0] else None
            turn = not turn if f.box == last else False
            last = f.box
            key = (horizontal or vertical) if turn else (vertical or horizontal)
            self.key(key or "DPAD_RIGHT", pause=0.7)
        hits = [n for n in self.nodes() if rx.search(n.text) or rx.search(n.desc)]
        if ok and hits:
            self.sh("input tap %d %d" % hits[max(-len(hits), min(index, len(hits) - 1))].center)
            time.sleep(1)
            return None
        raise Fail("the focus does not reach " + pattern)

    # -- input
    def key(self, *names, pause=0.6):
        for n in names:
            self.sh("input keyevent " + n)
            time.sleep(pause)

    def tap(self, pattern, seconds=15):
        n = self.wait(pattern, seconds)
        self.sh("input tap %d %d" % n.center)
        time.sleep(0.8)

    # -- app
    def pid(self):
        return self.sh("pidof " + PKG).strip().split(" ")[0]

    def stop(self):
        self.sh("am force-stop " + PKG)

    def launch(self):
        self.sh("am start -n " + ACTIVITY)

    def front(self):
        """Package of the app in front."""
        out = self.sh("dumpsys window windows 2>/dev/null | grep -E 'mCurrentFocus|mFocusedApp'")
        if "/" not in out:
            out = self.sh("dumpsys activity activities | grep -E 'mResumedActivity|mFocusedActivity|topResumedActivity'")
        m = re.search(r"([a-zA-Z0-9_]+(?:\.[a-zA-Z0-9_]+)+)/", out)
        return m.group(1) if m else ""

    def ready(self, seconds=90):
        """Waits for Home; answers "Who's watching?" with the main profile and closes the notice about a new version."""
        end = time.time() + seconds * self.slow
        while True:
            nodes = self.nodes()
            if self.find(r"^Who's watching\?$", nodes):
                self.select(r"^Main profile$")
            elif self.find(r"^Later$", nodes):
                self.sh("input tap %d %d" % self.find(r"^Later$", nodes).center)
            elif self.find(HOME_LABELS, nodes):
                return
            check(time.time() < end, "no Home page after %d s (screen: %s)" % (seconds, " | ".join(n.label for n in nodes if n.label)[:200]))
            time.sleep(1)

    def home(self):
        """Fresh app process on the Home page, remote mode (the first key after a touch only ends the touch mode)."""
        self.stop()
        self.launch()
        self.ready()
        time.sleep(3)

    def sounding(self):
        """True while the app has a running audio track (also at volume 0); see [by_picture]."""
        if self.by_picture:
            first = self.adb("exec-out", "screencap", binary=True)
            time.sleep(1.5)
            return bool(self.pid()) and first[64:] != self.adb("exec-out", "screencap", binary=True)[64:]
        pid = self.pid()
        return any("/" + pid + " " in l and "state:started" in l for l in self.sh("dumpsys audio").splitlines()
                   if "AudioPlaybackConfiguration" in l) if pid else False

    def plays(self, seconds=25):
        end = time.time() + seconds
        while time.time() < end:
            if self.sounding():
                return True
            time.sleep(1)
        return False

    def crashes(self):
        """Crashes of the app. Not every FATAL EXCEPTION: the tool that reads the screen (uiautomator) can crash too."""
        return [l for l in self.adb("logcat", "-d", "-v", "brief", timeout=90).splitlines()
                if re.search(r"AndroidRuntime.*Process: " + re.escape(PKG) + r"\b", l) or ("ANR in " + PKG in l)]

    def type_search(self, text, opened=False):
        """Search page: types [text] on the app's own keyboard."""
        if not opened:
            self.tap(r"^Search\.\.\.$")
        time.sleep(1)
        keys = self.nodes()
        for ch in text:
            n = next((n for n in keys if n.text == ("Space" if ch == " " else ch)), None)
            check(n, "key %r is missing on the search keyboard" % ch)
            self.sh("input tap %d %d" % n.center)
            time.sleep(0.25)
        if not opened and not self.find("^" + re.escape(text) + "$"):   # a slow device dropped a letter: once more
            clear = self.find(r"^Clear all$")
            if clear:
                self.sh("input tap %d %d" % clear.center)
                time.sleep(1)
                return self.type_search(text, opened=True)
        later = self.find(r"^Later$")   # the notice about a new version came up while typing
        if later:
            self.sh("input tap %d %d" % later.center)
            time.sleep(1)
            self.tap(r"^Clear all$")
            self.type_search(text, opened=True)

    def search(self, text, result):
        """Searches [text] and opens the hit [result] with the remote's keys."""
        self.type_search(text)
        hits = lambda nodes: [n for n in nodes if n.text == result and n.box[0] > 680 and n.box[1] > 800]
        end = time.time() + 25 * self.slow
        while not hits(self.nodes()):
            check(time.time() < end, "search for %r does not show %r" % (text, result))
            time.sleep(1)
        self.go_to(lambda nodes: hits(nodes)[0].center if hits(nodes) else None)
        self.key("DPAD_CENTER", pause=1.5)

    def go_to(self, target, presses=30):
        """Moves the focus with the remote's keys onto the card above the text at [target]. No touch: after a touch Android
        gives buttons no focus until the next key, which never happens on a TV."""
        for _ in range(presses):
            nodes = self.nodes()   # one reading for both: it is the slow part
            f, t = self.focused(nodes), target(nodes)
            if f and t:
                x, y, (l, u, r, d) = t[0], t[1] - 80, f.box
                if l <= x <= r and u <= y <= d:
                    return
                self.key("DPAD_RIGHT" if r < 680 or (x > r and u <= y <= d) else "DPAD_DOWN" if y > d else "DPAD_UP" if y < u else "DPAD_LEFT")
            else:
                self.key("DPAD_RIGHT")
        raise Fail("the focus does not reach the hit")


class Run:
    def __init__(self, tv, mock):
        self.tv, self.mock, self.source = tv, mock, None
        self.after_clear = None      # called between "pm clear" and the first start (T-611: the app language)
        self.app_port = mock.port    # port of the mock as the device sees it
        self.form = None             # fields for the phone page instead of the mock playlist (T-611: an own playlist)

    def setup(self, source):
        """Clean app with the mock playlist of [source], added through the phone page."""
        tv, base = self.tv, "http://%s:%d" % (self.tv.host, self.app_port)
        self.mock.base = PROFILES.get(source, {})
        self.mock.fault()
        tv.stop()
        tv.sh("pm clear " + PKG)
        time.sleep(1)
        if self.after_clear:
            self.after_clear()
        tv.launch()
        code = tv.wait(r"^\d{4}$", 90).text   # pairing code beside the QR code
        port = 18900 + self.mock.port % 100
        tv.adb("forward", "tcp:%d" % port, "tcp:8765")
        form = {"xtream": {"url": base + "/get.php?username=demo&password=demo&type=m3u_plus"},
                "m3u": {"url": base + "/playlist.m3u"},
                "stalker": {"portal": base + "/c/", "mac": "00:1A:79:00:00:01"},
                "portal": {"portal": base + "/c/", "mac": "00:1A:79:00:00:01"}}[source]
        data = urllib.parse.urlencode({"code": code, **(self.form or form)}).encode()
        with urllib.request.urlopen("http://127.0.0.1:%d/send" % port, data, timeout=20) as r:
            check(r.status == 200, "the phone page did not accept the playlist")
        sent = time.time()
        end, on_home = time.time() + (900 if self.form else 300), HOME_LABELS   # a large playlist of your own loads longer
        while not tv.find(on_home):
            check(time.time() < end, "no Home page 5 minutes after adding the playlist")
            # A tap, not OK: an OK too many would press "Load" on the next page, which keeps only some countries
            for b in (r"^Choose on the TV$", r"^Load everything", r"^Start watching"):
                n = tv.find(b)
                if n:
                    tv.sh("input tap %d %d" % n.center)
                    break
            time.sleep(2)
        self.import_seconds = round(time.time() - sent)   # the speed test: playlist sent until Home is there
        time.sleep(8)
        later = tv.find(r"^Later$")   # the notice about a new version
        if later:
            tv.sh("input tap %d %d" % later.center)
            time.sleep(1)
        self.source = source


def local_ip():
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
        s.connect(("192.0.2.1", 9))   # no packet is sent, this only picks the network card
        return s.getsockname()[0]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--device", help="adb serial")
    ap.add_argument("--apk", help="debug APK to install first")
    ap.add_argument("--only", help="scenario ids, comma separated")
    ap.add_argument("--keep", action="store_true", help="use the app as it is (playlist of the mock already added)")
    ap.add_argument("--out", default=os.path.join(ROOT, "build", "tv-e2e"))
    ap.add_argument("--state", default=os.path.join(MOCK, ".state"), help="folder with the mock's videos")
    ap.add_argument("--port", type=int, default=8198)
    ap.add_argument("--wipe-test-app", action="store_true", help="allow clearing the test build's data on a real device")
    ap.add_argument("--list", action="store_true")
    o = ap.parse_args()
    if o.list:
        for i, t, s, _ in SCENARIOS:
            print("%-4s %-8s %s" % (i, s, t))
        return 0
    if not o.device:
        ap.error("--device is required")
    only = set(o.only.split(",")) if o.only else None
    unknown = (only or set()) - {s[0] for s in SCENARIOS}
    if unknown:
        ap.error("unknown scenario: " + ", ".join(sorted(unknown)))
    os.makedirs(o.out, exist_ok=True)
    tv = Tv(o.device, o.out, "10.0.2.2")
    emulator = tv.sh("getprop ro.kernel.qemu").strip() == "1" or tv.sh("getprop ro.boot.qemu").strip() == "1"
    if not emulator:
        if not (o.wipe_test_app or o.keep):
            sys.exit("%s is not an emulator. The run clears the data of %s; add --wipe-test-app if that is fine." % (o.device, PKG))
        tv.host = local_ip()
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(143))   # so that the mock is stopped below
    mock = Mock(o.state, o.port)
    mock.start()
    volume = re.search(r"volume is (\d+)", tv.sh("cmd media_session volume --stream 3 --get"))
    results = []
    try:
        tv.sh("cmd media_session volume --stream 3 --set 0")
        tv.sh("am force-stop com.ipvio.stream")
        if o.apk:
            r = tv.adb("install", "-r", o.apk, timeout=180)
            if "Success" not in r:
                sys.exit("install failed: " + r.strip())
        tv.adb("logcat", "-c")
        run = Run(tv, mock)
        for source in ("xtream", "m3u", "stalker", "portal"):
            todo = [s for s in SCENARIOS if s[2] == source and (not only or s[0] in only)]
            if not todo:
                continue
            if source == "portal" and not mock.big_portal():
                print("     no portal_snapshot.json: %s not run" % ", ".join(s[0] for s in todo))
                continue
            if o.keep:
                run.source = source
            else:
                t0 = time.time()
                try:
                    run.setup(source)
                    print("     set up: %s, %.0f s" % (source, time.time() - t0), flush=True)
                except (Fail, OSError) as e:
                    tv.shot("setup-" + source)
                    results += [{"id": i, "title": t, "result": "FAIL", "why": "setup: %s" % e} for i, t, _, _ in todo]
                    print("FAIL setup %s: %s" % (source, e), flush=True)
                    continue
            for ident, title, _, f in todo:
                mock.fault()
                before, t0, why = len(tv.crashes()), time.time(), ""
                try:
                    tv.home()
                    why = f(run) or ""
                    check(len(tv.crashes()) == before, "the app crashed")
                    result = "PASS"
                except Skip as e:
                    result, why = "SKIP", str(e)
                except (Fail, subprocess.TimeoutExpired) as e:
                    result, why = "FAIL", str(e)
                tv.shot(ident)
                results.append({"id": ident, "title": title, "result": result, "why": why, "seconds": round(time.time() - t0)})
                print("%-4s %-4s %4.0f s  %s%s" % (result, ident, time.time() - t0, title, "  -- " + why if why else ""), flush=True)
    finally:
        mock.stop()
        tv.stop()
        if volume:
            tv.sh("cmd media_session volume --stream 3 --set " + volume.group(1))
        with open(os.path.join(o.out, "results.json"), "w") as f:
            json.dump(results, f, indent=1)
    bad = [r for r in results if r["result"] == "FAIL"]
    print("%d passed, %d failed, %d skipped" % (sum(r["result"] == "PASS" for r in results), len(bad), sum(r["result"] == "SKIP" for r in results)))
    return 1 if bad else 0


if __name__ == "__main__":
    import tv_e2e_scenarios  # noqa: F401  (registers the scenarios)
    sys.exit(main())
