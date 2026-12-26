"""The hard rules of set A, checked without a device: python3 -m unittest test_safeset (in this folder).

The simulated TV shows the app in German (labels taken from the dictionaries at run time) and puts buttons that change
data next to the channels. Every adb call and every confirmed element is recorded.
"""
import os, sys, tempfile, time, unittest
from xml.sax.saxutils import quoteattr

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path[:0] = [HERE, os.path.dirname(HERE)]
import tv_e2e as e2e      # noqa: E402
import safeset            # noqa: E402

DICTS = os.path.join(HERE, "..", "..", "..", "app", "src", "main", "java", "com", "ipvio", "stream")
TABLE = safeset.labels_table(DICTS)


def german(english):
    """What a German app shows: the key of the dictionaries (the first key that translates to [english])."""
    keys = {c[0].lower(): c[0] for _, c in safeset.read_rows(DICTS)}
    return next((keys[k] for k, v in TABLE.items() if v == english and k in keys and k != english.lower()), english)


MENU = ["Home", "Live TV", "Movies", "Series", "Search", "Settings", "Sports"]
BAD = ["Delete", "Download", "Update"]
SHOWN = {e: german(e) for e in MENU + BAD + ["Play", "Watch now", "Continue watching", "Enter PIN"]}


class FakeTv:
    """A side menu on the left, a column of cards on the right; on the first card sits nothing dangerous, below it do."""

    def __init__(self):
        self.page, self.column, self.row, self.playing = "Home", 0, 0, False
        self.calls, self.confirmed = [], []
        self.plays_at_once = False
        self.cards, self.heading = None, None   # other cards than usual; a text on the screen that cannot be focused

    def content(self):
        if self.cards:
            return self.cards
        if self.page == "Search":
            return ["a", "n"]
        if self.page == "detail":
            return [SHOWN["Play"], SHOWN["Download"]]
        return ["SPORT ARENA 1 HD", "News 24"] + [SHOWN[b] for b in BAD]

    def xml(self):
        nodes = []
        def add(text, x, y, w, h, focused):
            nodes.append('<node text=%s content-desc="" focused="%s" bounds="[%d,%d][%d,%d]" />' % (
                quoteattr(text), str(focused).lower(), x, y, x + w, y + h))
        # As on the real TV: the side bar is a container without text of its own, the entries sit inside it
        bar = []
        for i, name in enumerate(MENU):
            bar.append('<node text=%s content-desc="" focused="%s" bounds="[%d,%d][%d,%d]" />' % (
                quoteattr(SHOWN[name]), str(self.column == 0 and self.row == i).lower(), 20, 150 + 90 * i, 220, 150 + 90 * i + 70))
        nodes.append('<node text="" content-desc="" focused="false" bounds="[0,0][240,1080]">%s</node>' % "".join(bar))
        for i, name in enumerate(self.content()):
            add(name, 600, 300 + 130 * i, 400, 100, self.column == 1 and self.row == i)
        if self.heading:
            add(self.heading, 600, 230, 400, 40, False)
        return "<?xml version='1.0'?><hierarchy>%s</hierarchy>" % "".join(nodes)

    def press(self, key):
        if key == "DPAD_LEFT" and self.column == 1:
            self.column, self.row = 0, 0
        elif key == "DPAD_RIGHT" and self.column == 0:
            self.column, self.row = 1, 0
        elif key in ("DPAD_UP", "DPAD_DOWN"):
            size = len(MENU) if self.column == 0 else len(self.content())
            self.row = max(0, min(size - 1, self.row + (1 if key == "DPAD_DOWN" else -1)))
        elif key == "BACK":
            self.playing, self.column, self.row = False, 0, 0
        elif key == "DPAD_CENTER":
            if self.column == 0:
                self.page = MENU[self.row]
            else:
                label = self.content()[self.row]
                self.confirmed.append(label)
                if self.page == "Live TV" or label == SHOWN["Play"] or self.plays_at_once:
                    self.playing = True
                if self.page == "Movies":
                    self.page, self.row = "detail", 0

    def adb(self, tv, *args, **kw):
        self.calls.append(args)
        if args[0] == "exec-out":
            return b"png" if args[1] == "screencap" else self.xml()
        cmd = args[1] if args[0] == "shell" else ""
        if cmd.startswith("input keyevent "):
            self.press(cmd.split()[-1])
        if cmd.startswith("pidof"):
            return "42\n"
        if cmd.startswith("dumpsys window"):
            return "mCurrentFocus=Window{1 u0 %s/x}" % tv.pkg
        if cmd == "dumpsys audio":
            return "AudioPlaybackConfiguration piid:1 u/pid:10/42 state:%s \n" % ("started" if self.playing else "stopped")
        return ""


class SafeSet(unittest.TestCase):
    def setUp(self):
        self.fake = FakeTv()
        self.real_adb, self.real_sleep = e2e.Tv.adb, time.sleep
        fake = self.fake
        e2e.Tv.adb = lambda tv, *a, **k: fake.adb(tv, *a, **k)
        clock = [time.time()]
        self.real_time = time.time
        time.time = lambda: clock[0]
        time.sleep = lambda s: clock.__setitem__(0, clock[0] + s)
        self.out = tempfile.mkdtemp()
        self.tv = safeset.Guard("x", self.out, safeset.NORMAL)
        self.walk = safeset.Walk(self.tv, TABLE)

    def tearDown(self):
        e2e.Tv.adb, time.sleep, time.time = self.real_adb, self.real_sleep, self.real_time

    def test_forbidden_commands_never_reach_the_device(self):
        p = safeset.NORMAL
        for args in (("install", "-r", "a.apk"), ("uninstall", p), ("shell", "pm clear " + p), ("shell", "pm uninstall " + p),
                     ("exec-out", "run-as %s ls" % p), ("forward", "tcp:1", "tcp:2"), ("shell", "input tap 1 1"),
                     ("shell", "input text abc"), ("shell", "input keyevent --longpress DPAD_CENTER"),
                     ("shell", "input keyevent DPAD_CENTER"), ("shell", "settings put global x 1"), ("shell", "am force-stop " + p + "; pm clear " + p),
                     ("shell", "am start -n %s/.Other" % p), ("push", "a", "b"), ("shell", "rm -rf /sdcard")):
            self.assertRaises(safeset.Forbidden, self.tv.adb, *args)
        self.assertEqual([], self.fake.calls)

    def test_a_menu_entry_is_found_past_the_container_that_holds_the_bar(self):
        # The bar's container carries every name as inner text; it must not be taken for the entry itself
        self.walk.menu("Movies")
        self.assertEqual("Movies", self.fake.page)
        self.assertEqual([], self.fake.confirmed)

    def test_a_container_of_the_bar_is_no_menu_entry(self):
        import xml.etree.ElementTree as ET
        bar = ET.fromstring("<node text='' content-desc='' bounds='[0,0][240,1080]'>"
                            "<node text='Home' content-desc='' bounds='[20,150][220,220]'/>"
                            "<node text='Movies' content-desc='' bounds='[20,240][220,310]'/></node>")
        container, leaf = e2e.Node(bar), e2e.Node(bar[1])
        self.assertFalse(self.walk.in_menu(container))
        self.assertTrue(self.walk.in_menu(leaf))

    def test_a_missing_menu_entry_is_reported_as_missing(self):
        self.assertRaises(safeset.NotHere, self.walk.menu, "Sports Hub Extra")

    def test_labels_of_a_german_app_are_read_as_english(self):
        for english, shown in SHOWN.items():
            self.assertEqual(english, self.walk.en(shown), shown)
        self.assertNotEqual(SHOWN["Delete"], "Delete")

    def test_ok_is_refused_on_buttons_that_change_something(self):
        for row in (2, 3, 4):
            self.fake.column, self.fake.row = 1, row
            self.assertRaises(safeset.NotHere, self.walk.ok_card)
        self.assertEqual([], self.fake.confirmed)

    def test_ok_never_starts_or_resumes_a_movie_as_a_card(self):
        self.fake.column = 1
        for cards, heading in (([SHOWN["Watch now"]], None), (["Night Guardian"], SHOWN["Continue watching"]),
                               (["Night Guardian"], SHOWN["Watch now"]), ([SHOWN["Play"]], None)):
            self.fake.cards, self.fake.heading = cards, heading
            self.assertRaises(safeset.NotHere, self.walk.ok_card)
        self.fake.cards, self.fake.heading = [SHOWN["Watch now"], "Night Guardian"], None
        self.assertRaises(safeset.NotHere, self.walk.down_to_card)   # the big picture stays on the screen
        self.assertEqual([], self.fake.confirmed)

    def test_a_card_that_plays_at_once_is_left_at_once(self):
        self.fake.plays_at_once = True
        self.assertRaises(safeset.NotHere, safeset.open_title, self.walk)
        self.assertEqual(1, len(self.fake.confirmed))
        self.assertFalse(self.fake.playing)

    def test_the_test_app_is_told_from_the_normal_app(self):
        import full_test, zipfile
        for name, enc, good in ((e2e.PKG, "utf-16-le", True), (safeset.NORMAL, "utf-16-le", False), (e2e.PKG, "utf-8", True)):
            apk = os.path.join(self.out, "a.apk")
            with zipfile.ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"\x03\0" + (name + "\0").encode(enc))
            self.assertEqual(good, full_test.is_test_app(apk), name)

    def test_nothing_is_entered_on_a_pin_page(self):
        self.fake.column = 1
        for cards, heading in ((["1", "2", "3"], None), (["Night Guardian"], SHOWN["Enter PIN"])):
            self.fake.cards, self.fake.heading, self.fake.row = cards, heading, 0
            self.assertRaises(safeset.NotHere, self.walk.ok_card)
            self.assertRaises(safeset.NotHere, self.walk.ok_letter, "1")
        self.assertEqual([], self.fake.confirmed)

    def test_the_whole_walk_confirms_nothing_dangerous(self):
        done = {}
        safeset.walk(self.walk, done, self.out, "normal", lambda _: None, lambda: None)
        self.assertEqual(len(safeset.STEPS), len(done))
        for shown in (SHOWN[b] for b in BAD):
            self.assertNotIn(shown, self.fake.confirmed)
        self.assertEqual([], [i for i, r in done.items() if r["result"] == "SKIP"])
        self.assertEqual("PASS", done["A03"]["result"], done["A03"])
        self.assertEqual("PASS", done["A10"]["result"], done["A10"])
        self.assertEqual("N/A", done["A13"]["result"], "a page without a menu entry")

    def test_report_keeps_no_address_or_account(self):
        text = safeset.redact("GET http://u.example/get.php?username=a&password=b from 192.168.1.2:80 password=zz a@b.de 00:1A:79:00:00:01")
        for secret in ("u.example", "192.168", "zz", "a@b.de", "00:1A"):
            self.assertNotIn(secret, text)


if __name__ == "__main__":
    unittest.main()
