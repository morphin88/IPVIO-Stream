"""The speed comparison (T-627) without a stick: python3 -m unittest test_speed_compare (in this folder).

A simulated TV answers every adb command: two test installs, the first start with its pairing code, the content choice,
the menu and the pages. The clock is simulated, so a whole run takes seconds.
"""
import json, os, re, subprocess, sys, tempfile, time, unittest, zipfile
from unittest import mock
from xml.sax.saxutils import quoteattr

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.join(HERE, "full")]
import safeset                      # noqa: E402
import speed_compare as sc          # noqa: E402
import tv_e2e as e2e                # noqa: E402

DICTS = os.path.join(HERE, "..", "..", "app", "src", "main", "java", "com", "ipvio", "stream")
GRADLE = os.path.join(HERE, "..", "..", "app", "build.gradle.kts")
LOGIN = "http://provider-host.example.com:8080/get.php?username=someuser77&password=S3cretPass&type=m3u_plus"
MENU = ["Home", "Live TV", "Movies", "Series", "EPG", "Sports"]      # Search is hidden by default
CHANNELS = ["Secret Channel HD", "News 24", "Films One", "Kids Two"]


class FakeStick:
    def __init__(self, free_mb=4000, per_app_mb=600):
        self.free, self.per_app = free_mb, per_app_mb
        self.apps = {sc.NORMAL: {"data": True}}      # the maintainer's app
        self.calls, self.front, self.volume = [], None, 7
        self.page, self.column, self.row, self.playing, self.typed = "Home", 0, 0, False, ""
        self.loads = 0      # readings of the Sports Hub that still say "Loading"

    # -- screen
    def app(self):
        return self.apps.get(self.front)

    def screen(self):
        """[(text, x, y, focused, in the menu)]"""
        a = self.app()
        if not a:
            return []
        if a.get("step") == "code":
            return [("Scan the code", 600, 300, False, False), ("4711", 600, 500, False, False)]
        if a.get("step") == "choice":
            return [("Load", 600, 300, True, False), ("Load everything", 1000, 300, False, False)]
        if a.get("step") == "discover":
            return [("Turn on Discover", 600, 300, True, False), ("Skip for now", 1000, 300, False, False)]
        menu = [(n, 20, 150 + 90 * i, self.column == 0 and self.row == i, True) for i, n in enumerate(MENU)]
        if self.page == "Sports" and self.loads:
            self.loads -= 1
            return menu + [("Loading games …", 600, 300, False, False)]
        content = {"detail": ["Play", "About this film", "Cast"], "Search": ["a", "n", "Suggested"] + (["A hit", "Another hit"] if len(self.typed) > 1 else [])}
        labels = content.get(self.page, CHANNELS)
        field = [("Search...", 600, 40, False, False)] if self.page == "Home" else []
        return menu + field + [(n, 600, 300 + 130 * i, self.column == 1 and self.row == i, False) for i, n in enumerate(labels)]

    def xml(self):
        out = []
        for text, x, y, focused, _ in self.screen():
            out.append('<node text=%s content-desc="" focused="%s" bounds="[%d,%d][%d,%d]" />'
                       % (quoteattr(text), str(focused).lower(), x, y, x + 200, y + 70))
        return "<?xml version='1.0'?><hierarchy>%s</hierarchy>" % "".join(out)

    def labels(self):
        return [t for t, *_ in self.screen()]

    def press(self, key):
        if key in ("DPAD_LEFT", "21") and self.column == 1:
            self.column, self.row = 0, MENU.index(self.page) if self.page in MENU else 0
        elif key in ("DPAD_RIGHT", "22") and self.column == 0:
            self.column, self.row = 1, 0
        elif key in ("DPAD_UP", "DPAD_DOWN", "19", "20"):
            size = len(MENU) if self.column == 0 else 4
            self.row = max(0, min(size - 1, self.row + (1 if key in ("DPAD_DOWN", "20") else -1)))
        elif key == "BACK":
            self.playing = False
            if self.page == "detail":
                self.page = "Movies"
            self.column = 0
        elif key == "HOME":
            self.front = None
        elif key == "DPAD_CENTER":
            if self.column == 0:
                self.page, self.typed = MENU[self.row], ""
                self.loads = 3 if self.page == "Sports" else 0
            elif self.page == "Live TV" or (self.page == "detail" and self.row == 0):
                self.playing = True
            elif self.page == "Movies":
                self.page, self.row = "detail", 0

    def tap(self, x, y):
        for text, nx, ny, *_ in self.screen():
            if nx <= x <= nx + 200 and ny <= y <= ny + 70:
                if text == "Load everything":
                    self.app()["step"] = "discover"
                elif text == "Skip for now":
                    self.app()["step"] = "home"
                elif text == "Search...":
                    self.page, self.typed = "Search", ""
                elif self.page == "Search" and len(text) == 1:
                    self.typed += text

    # -- adb
    def adb(self, tv, *args, **kw):
        self.calls.append(args)
        if args[0] == "install":
            pkg = sc.PKGS[sc.apk_app(args[-1])]
            if self.free < self.per_app:
                return "Failure [INSTALL_FAILED_INSUFFICIENT_STORAGE]"
            self.free -= self.per_app
            self.apps[pkg] = {"step": "code"}
            return "Success\n"
        if args[0] == "uninstall":
            del self.apps[args[-1]]
            self.free += self.per_app
            return "Success\n"
        if args[0] == "exec-out":
            return b"png" if args[1] == "screencap" else self.xml()
        if args[0] == "logcat" or args[0] == "forward":
            return ""
        c = args[1]
        if "/proc/uptime" in c:
            keys = c.split("input keyevent ")[1].split(";")[0].split()
            for k in keys:
                self.press(k)
            slower = 0.05 if self.front == sc.PKGS["A"] else 0.02
            return "100.00 1.00 %.2f 1.00\n" % (100 + len(keys) * slower)
        if c.startswith("input keyevent "):
            self.press(c.split()[-1])
        elif c.startswith("input tap "):
            self.tap(*[int(v) for v in c.split()[2:]])
        elif c.startswith("am start"):
            self.front = c.split("-n ")[1].split("/")[0]
            self.page, self.column, self.row, self.playing = "Home", 0, 0, False
            return "TotalTime: %d\n" % (2000 if self.front == sc.PKGS["A"] else 1400)
        elif c.startswith("am force-stop "):
            if self.front == c.split()[-1]:
                self.front, self.playing = None, False
        elif c.startswith("pm list packages "):
            return "".join("package:%s\n" % p for p in self.apps if p == c.split()[-1])
        elif c.startswith("df -k"):
            return "Filesystem 1K-blocks Used Available Use%% Mounted on\n/dev/x 9000000 1 %d 1%% /data\n" % (self.free * 1024)
        elif c.startswith("pidof"):
            return "42\n"
        elif c.startswith("cat /proc/42/stat"):
            return "42 (x) S " + " ".join(["1"] * 20)
        elif c.startswith("dumpsys window"):
            return "mCurrentFocus=Window{1 u0 %s/x}" % (self.front or "launcher.of.tv")
        elif c == "dumpsys audio":
            return "AudioPlaybackConfiguration u/pid:10/42 state:%s \n" % ("started" if self.playing else "stopped")
        elif c.startswith("dumpsys gfxinfo") and not c.endswith("reset"):
            return "Total frames rendered: 100\nJanky frames: 5 (5.00%)\n90th percentile: 16ms\nHISTOGRAM: 16ms=95 150ms=2\n"
        elif c.startswith("dumpsys meminfo"):
            return "TOTAL PSS:   204800\n"
        elif c.startswith("cmd package compile"):
            return "Success\n"
        return ""


class Simulated(unittest.TestCase):
    def setUp(self):
        self.work = tempfile.mkdtemp()
        self.real = (e2e.Tv.adb, time.time, time.sleep)
        clock = [time.time()]
        time.time = lambda: clock.__setitem__(0, clock[0] + 0.05) or clock[0]
        time.sleep = lambda s: clock.__setitem__(0, clock[0] + s)
        self.apks = {}
        for app, pkg in sc.PKGS.items():
            self.apks[app] = os.path.join(self.work, app + ".apk")
            with zipfile.ZipFile(self.apks[app], "w") as z:
                z.writestr("AndroidManifest.xml", (pkg + "\0").encode("utf-16-le"))

    def tearDown(self):
        e2e.Tv.adb, time.time, time.sleep = self.real

    def run_it(self, fake, playlist=LOGIN):
        e2e.Tv.adb = lambda tv, *a, **k: fake.adb(tv, *a, **k)
        tv = sc.Stick("x", self.work)
        tv.mute = lambda: None
        walkers = {a: safeset.Walk(tv, sc.label_table(DICTS)) for a in "AB"}
        state = sc.State(os.path.join(self.work, "state.json"), True)
        state["shas"] = {"A": "aaaa111111", "B": "bbbb222222"}
        sent, logged = [], []

        class Answer:
            status = 200

            def __enter__(self):
                return self

            def __exit__(self, *a):
                return False

        def urlopen(url, data, timeout=0):
            sent.append((url, data))
            fake.app()["step"] = "choice"
            return Answer()

        secrets = sc.login_values(playlist)
        with mock.patch("urllib.request.urlopen", urlopen), mock.patch.object(sc, "say", lambda t: logged.append(t)):
            sc.measure(walkers, self.apks, playlist, state, logged.append, secrets, state.save)
        return state, sent, logged, secrets

    def check_the_maintainers_app_is_left_alone(self, fake):
        self.assertIn(sc.NORMAL, fake.apps)
        self.assertEqual({"data": True}, fake.apps[sc.NORMAL])
        for args in fake.calls:
            words = " ".join(args)
            self.assertNotRegex(words, r"(uninstall|pm clear|run-as).*com\.ipvio\.stream(?!\.speed)")

    def test_side_by_side_run_measures_both_builds(self):
        fake = FakeStick()
        state, sent, logged, secrets = self.run_it(fake)
        self.assertEqual("side by side", state["mode"])
        self.assertEqual(2 * sc.ROUNDS, len(state["done"]))
        self.assertEqual(["r1-A", "r1-B", "r2-B", "r2-A"], state["done"][:4])      # the order alternates
        self.assertEqual({}, state["crashes"])
        self.assertEqual({}, state["missed"], logged)
        for ident, *_ in sc.METRICS:
            self.assertGreaterEqual(len(state["data"][ident]["A"]), sc.ROUNDS, ident)
            self.assertGreaterEqual(len(state["data"][ident]["B"]), sc.ROUNDS, ident)
        self.assertEqual({"A": True, "B": True}, state["choice"])
        self.assertEqual(2, len(sent))
        self.assertIn(b"S3cretPass", sent[0][1])
        self.check_the_maintainers_app_is_left_alone(fake)

        text = sc.report(state)
        self.assertEqual([], sc.leaks(text, secrets))
        self.assertIn("| Cold start until the first picture | 2000 ms | 1400 ms | **faster** |", text)
        self.assertIn("| Memory in use after scrolling | 200 MB | 200 MB | no real difference |", text)
        self.assertNotIn("Secret Channel", text)
        with open(os.path.join(self.work, "state.json"), encoding="utf-8") as f:
            stored = f.read() + "\n".join(logged)
        for part in ("S3cretPass", "someuser77", "provider-host"):
            self.assertNotIn(part, stored)
            for args in fake.calls:
                self.assertNotIn(part, " ".join(args))

    def test_low_storage_measures_one_after_the_other(self):
        fake = FakeStick(free_mb=1000, per_app_mb=600)
        state, sent, logged, _ = self.run_it(fake)
        self.assertEqual("one at a time", state["mode"])
        self.assertEqual(4 * sc.BLOCK_ROUNDS, len(state["done"]))
        self.assertEqual("b0-r1-A", state["done"][0])
        self.assertLessEqual(len([p for p in fake.apps if p != sc.NORMAL]), 1)
        self.assertEqual(4, len(sent))      # A, B, A, B
        self.check_the_maintainers_app_is_left_alone(fake)

    def test_the_number_of_rounds_can_be_chosen(self):
        self.assertEqual(6, len(sc.schedule("side by side", sc.parse_args(["--rounds", "3"]).rounds)))
        self.assertEqual(2 * sc.ROUNDS, len(sc.schedule("side by side")))

    def test_a_full_stick_stops_with_a_message(self):
        with self.assertRaisesRegex(sc.Stop, "Only 300 MB are free"):
            self.run_it(FakeStick(free_mb=300))

    def test_nothing_but_the_test_ids_can_be_removed_or_replaced(self):
        for args in (("uninstall", sc.NORMAL), ("uninstall", sc.NORMAL + ".test"), ("shell", "pm clear " + sc.NORMAL),
                     ("shell", "pm uninstall -k " + sc.NORMAL), ("shell", "rm -rf /sdcard")):
            self.assertRaises(safeset.Forbidden, sc.check_allowed, args)
        other = os.path.join(self.work, "other.apk")
        with zipfile.ZipFile(other, "w") as z:
            z.writestr("AndroidManifest.xml", (sc.NORMAL + "\0").encode("utf-16-le"))
        self.assertRaises(safeset.Forbidden, sc.check_allowed, ("install", "-r", other))
        sc.check_allowed(("install", "-r", self.apks["A"]))
        sc.check_allowed(("uninstall", sc.PKGS["B"]))
        sc.check_allowed(("uninstall", sc.NORMAL), True)
        for args in (("uninstall", sc.NORMAL + ".test"), ("shell", "pm clear " + sc.NORMAL)):
            self.assertRaises(safeset.Forbidden, sc.check_allowed, args, True)

    def test_the_installed_app_is_removed_once_and_only_on_request(self):
        fake = FakeStick()
        e2e.Tv.adb = lambda tv, *a, **k: fake.adb(tv, *a, **k)
        tv, state, said = sc.Stick("x", self.work), {}, []
        self.assertRaises(safeset.Forbidden, tv.adb, "uninstall", sc.NORMAL)
        with mock.patch.object(sc, "say", said.append):
            sc.remove_installed_app(tv, state, lambda: None)
            sc.remove_installed_app(tv, state, lambda: None)
        self.assertNotIn(sc.NORMAL, fake.apps)
        self.assertEqual([("uninstall", sc.NORMAL)], [a for a in fake.calls if a[0] == "uninstall"])
        self.assertIn("UNINSTALLING", said[0])
        self.assertFalse(tv.may_remove_installed)
        self.assertFalse(sc.parse_args([]).remove_installed_app)


class Pieces(unittest.TestCase):
    def test_labels_of_a_german_app(self):
        table = sc.label_table(DICTS)
        rows = {c[1].lower(): c[0] for n, c in safeset.read_rows(DICTS) if len(c) >= 3}
        for english in ("Load everything", "Movies"):
            self.assertEqual(english, table[rows[english.lower()].lower()])

    def test_the_test_id_goes_into_the_release_build_only_once(self):
        with open(GRADLE, encoding="utf-8") as f:
            text = sc.inject(f.read(), "A")
        self.assertEqual(1, text.count('applicationIdSuffix = ".speeda"'))
        release = text[text.index("        release {"):]
        self.assertLess(release.index('.speeda'), release.index("optimization"))
        self.assertRaises(sc.Stop, sc.inject, "android {}", "A")

    def test_the_key_file_becomes_absolute(self):
        d = tempfile.mkdtemp()
        open(os.path.join(d, "k.jks"), "w").close()
        with open(os.path.join(d, "keystore.properties"), "w") as f:
            f.write("storeFile=k.jks\nstorePassword=a\nkeyAlias=b\nkeyPassword=c\\\\d\n")
        text = sc.keystore_text(d)
        self.assertIn("storeFile=%s\n" % os.path.join(d, "k.jks").replace("\\", "/"), text)
        self.assertIn("keyPassword=c\\\\d\n", text)
        self.assertRaises(sc.Stop, sc.keystore_text, tempfile.mkdtemp())

    def test_numbers_from_the_stick(self):
        got = sc.parse_gfx("Total frames rendered: 90\nJanky frames: 9 (10.00%)\n90th percentile: 24ms\nHISTOGRAM: 5ms=1 100ms=2 200ms=1\n")
        self.assertEqual({"frames": 90.0, "janky": 10.0, "p90": 24.0, "stalls": 3.0}, got)
        self.assertEqual(2.5, sc.parse_uptime("10.00 3.00 12.50 3.10\n"))
        self.assertIsNone(sc.parse_uptime("error"))

    def test_a_difference_within_the_noise_is_no_difference(self):
        self.assertEqual("no real difference", sc.verdict([1000, 1010, 990], [1080, 1070, 1090], "ms", 150))
        self.assertEqual("**slower**", sc.verdict([1000, 1010, 990], [1500, 1490, 1510], "ms", 150))
        self.assertEqual("no real difference", sc.verdict([1000, 2000, 3000], [1500, 2600, 3500], "ms", 150))
        self.assertEqual("**better**", sc.verdict([30, 31, 32], [10, 11, 12], "%", 4))
        self.assertEqual("not enough values", sc.verdict([1], [2, 3, 4], "s", 1))

    def test_the_report_is_refused_when_it_holds_an_address_or_the_login(self):
        secrets = sc.login_values(LOGIN)
        for bad in ("see http://x", "stick 10.0.0.150", "at provider-host.example.com", "user someuser77", "pw s3cretpass"):
            self.assertTrue(sc.leaks("| a | " + bad + " |", secrets), bad)
        self.assertEqual([], sc.leaks("| Cold start | 2000 ms | 1400 ms |\nAndroid 9. main `0a1b2c3d4e`.", secrets))
        numbers = sc.login_values("http://h.example/get.php?username=1400&password=200")
        self.assertTrue(sc.leaks("| 1400 ms |", numbers))       # rather refused than published
        self.assertEqual([], sc.leaks("| 14000 ms |", numbers))

    def test_no_playlist_is_a_clear_stop(self):
        with mock.patch.dict(os.environ, {"IPVIO_PLAYLIST": ""}):
            self.assertRaisesRegex(sc.Stop, "No playlist", sc.main, ["--work", tempfile.mkdtemp()])

    def test_the_report_goes_to_its_own_branch_only(self):
        root = tempfile.mkdtemp()
        origin, repo, work = (os.path.join(root, n) for n in ("origin.git", "repo", "work"))
        env = {"GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@t", "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@t"}
        os.makedirs(work)
        with mock.patch.dict(os.environ, env):
            subprocess.run(["git", "init", "-q", "--bare", "-b", "main", origin], check=True)
            subprocess.run(["git", "clone", "-q", origin, repo], check=True, capture_output=True)
            sc.git(repo, "commit", "-q", "--allow-empty", "-m", "start")
            sc.git(repo, "push", "-q", "origin", "HEAD:refs/heads/main")
            main = sc.git(repo, "rev-parse", "HEAD")
            path = os.path.join(work, "report.md")
            with mock.patch.object(sc, "REPO", repo):
                with open(path, "w") as f:
                    f.write("# Speed\nhttp://provider\n")
                self.assertRaisesRegex(sc.Stop, "NOT pushed", sc.push_report, work, path, "2026-01-02", [])
                with open(path, "w") as f:
                    f.write("# Speed\n| a | 1 |\n")
                self.assertEqual("docs/testing/speed/2026-01-02.md", sc.push_report(work, path, "2026-01-02", []))
                self.assertEqual("docs/testing/speed/2026-01-02-2.md", sc.push_report(work, path, "2026-01-02", []))
        self.assertEqual(main, sc.git(origin, "rev-parse", "main"))
        files = sc.git(origin, "ls-tree", "-r", "--name-only", sc.RESULT_BRANCH).split()
        self.assertEqual(["docs/testing/speed/2026-01-02-2.md", "docs/testing/speed/2026-01-02.md"], files)


if __name__ == "__main__":
    unittest.main()
