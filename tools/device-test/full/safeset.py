"""Set A of full_test.py: the safe walk that runs on the installed app (com.ipvio.stream) and on the test app.

It only looks, moves and plays. The rule is enforced in code, not by care: Guard refuses every adb command that is not on
its list, and OK can only be pressed through the four ok_* methods of Walk. test_safeset.py checks both.
"""
import glob, os, re, time

import tv_e2e as e2e

NORMAL = "com.ipvio.stream"
KEYS = ("DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT", "DPAD_CENTER", "BACK", "HOME", "MEDIA_PLAY_PAUSE",
        "MEDIA_REWIND", "CHANNEL_UP", "CHANNEL_DOWN", "KEYCODE_WAKEUP", "SHIFT_LEFT")
# Menu entries (English column of the app's dictionaries)
MENU = ("Home", "Movies", "Series", "Live TV", "Search", "Settings", "EPG", "Favorites", "My list", "History", "Sports",
        "Downloads", "Archive", "Discover", "Anime", "Kids")
PAGES = ("EPG", "Sports", "Favorites", "My list", "History", "Discover", "Downloads", "Archive")
BUTTONS = ("Play", "Cast", "Resume", "Play again", "More info", "Watch now", "TV guide", "Who's watching?", "Later", "Search...",
           "Continue watching", "Stop trailer", "Resume trailer", "Pause")
# Words that change something. An element that carries one is never confirmed, whatever the page.
DANGER = re.compile(r"(?i)\b(delete|remove|record\w*|download\w*|favou?rites?|add|reset|clear|update|install|restore|"
                    r"back ?up|sign|log ?(in|out)|connect|rename|hide|lock|unlock|pin|allow|yes|save|reload|refresh|buy|"
                    r"subscribe|send|share|export|import|sync|watched|my list|watch ?list|remind\w*|restart|ok|confirm|cancel|apply|"
                    r"accept|load|exit|quit|sort\w*|filter\w*|edit|manage|change|options|choose|enable|disable|newest|oldest)\b")
# Starts a title at once, perhaps one the viewer is in the middle of: never confirmed as a "card"
PLAYS = re.compile(r"(?i)^(play|resume|watch|continue|start|stop|pause|trailer|from the)\b")
# While one of these is on screen, OK on a card may resume a started movie (the "Continue watching" row, the big picture)
RESUMES = ("Continue watching", "Watch now", "Stop trailer", "Resume trailer")
LOADING = re.compile(r"(?i)^loading\b|\bis loading\b")
MOVIE_SECONDS = 15   # a place is kept from 30 s of playing on; a movie is never played that long


class Forbidden(Exception):
    """The test tried something the safe set does not do. A bug of the test, never a result of the app."""


class NotHere(Exception):
    """This page or button is not there: not available."""


# ---- labels in the language of the app ----

def read_rows(dict_dir):
    """Every row "German¦column¦..." of the app's dictionaries, with the file it is from."""
    for path in sorted(glob.glob(os.path.join(dict_dir, "Dict*.kt"))):
        with open(path, encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if "¦" in line and not line.startswith(("//", "*", "/*", "#")):
                    yield os.path.basename(path), [c.strip() for c in line.split("¦")]


def labels_table(dict_dir):
    """{text on screen in any language, lower case: English} for the menu, the buttons, "Loading" and every word of DANGER."""
    rows = list(read_rows(dict_dir))
    wanted = {w.lower() for w in MENU + BUTTONS}
    english = {}   # German key -> English, from the rows that carry an English column
    for name, c in rows:
        if len(c) >= 3 or name.startswith("DictEn"):
            en = c[1]
            if en.lower() in wanted or DANGER.search(en) or LOADING.search(en):
                english.setdefault(c[0], en)
    table = {}
    for _, c in rows:
        en = english.get(c[0])
        if en:
            for cell in c:
                if cell:
                    table.setdefault(cell.lower(), en)
    for key, en in english.items():
        table[key.lower()] = en
    for w in MENU + BUTTONS:
        table[w.lower()] = w
    return table


def redact(text):
    """No address, account or token in anything that goes into the report."""
    text = re.sub(r"(?i)\b(?:https?|rtsp|rtmp|udp)://\S+", "<url>", text or "")
    text = re.sub(r"(?i)\b(username|password|user|pass|token|key|mac)=[^&\s\"']+", r"\1=<hidden>", text)
    text = re.sub(r"\b(?:[0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}\b", "<mac>", text)
    text = re.sub(r"\b\d{1,3}(\.\d{1,3}){3}(:\d+)?\b", "<ip>", text)
    return re.sub(r"[\w.+-]+@[\w-]+\.\w+", "<mail>", text)


# ---- the guard ----

class Guard(e2e.Tv):
    """A Tv that can only look, move and play in the app [pkg]. Every adb call goes through [allowed]."""

    def __init__(self, serial, out, pkg):
        super().__init__(serial, out, "127.0.0.1")
        self.pkg = pkg
        self.ok_open = False

    def allowed(self, args):
        p = re.escape(self.pkg)
        if args[0] == "shell" and len(args) == 2:
            c = args[1]
            key = re.fullmatch(r"input keyevent (\w+)", c)
            if key:
                return key.group(1) in KEYS and (key.group(1) != "DPAD_CENTER" or self.ok_open)
            return bool(re.fullmatch(
                r"am start (-W )?-n %s/com\.ipvio\.stream\.MainActivity|am force-stop %s|pidof %s|getprop [\w.]+|"
                r"pkill -f uiautomator|echo alive|dumpsys audio|dumpsys gfxinfo %s( reset)?|dumpsys meminfo %s|"
                r"dumpsys window windows 2>/dev/null \| grep -E 'mCurrentFocus\|mFocusedApp'|"
                r"dumpsys activity activities \| grep -E 'mResumedActivity\|mFocusedActivity\|topResumedActivity'" % (p, p, p, p, p), c))
        if args[0] == "exec-out":
            f = "/data/local/tmp/ipvio_ui.xml"
            return tuple(args[1:]) in (("uiautomator", "dump", "/dev/tty"), ("screencap", "-p"), ("screencap",),
                                       ("rm -f %s; uiautomator dump %s >/dev/null 2>&1; cat %s 2>/dev/null" % (f, f, f),))
        if args[0] == "logcat":
            return args[1:2] in (("-c",), ("-d",))
        return False

    def adb(self, *args, **kw):
        if not self.allowed(args):
            raise Forbidden("not allowed in the safe set: adb %s" % " ".join(args)[:120])
        return super().adb(*args, **kw)

    def launch(self):
        self.sh("am start -n %s/com.ipvio.stream.MainActivity" % self.pkg)

    def stop(self):
        self.sh("am force-stop " + self.pkg)

    def pid(self):
        return self.sh("pidof " + self.pkg).strip().split(" ")[0]

    def close_system_dialog(self, nodes):
        title = next((n.text for n in nodes if re.search(r"isn't responding|keeps stopping|has stopped|reagiert nicht|wurde beendet|wird wiederholt beendet", n.text)), None)
        if not title:
            return False
        self.system_dialogs.append(title)
        self.key("BACK")   # no tap in the safe set
        return True


# ---- the walk ----

class Walk:
    ok_pause = 1.5   # seconds after OK; the speed test sets 0 to take the time from the OK

    def __init__(self, tv, table):
        self.tv, self.table = tv, table
        self.size = (1920, 1080)

    def en(self, text):
        return self.table.get((text or "").strip().lower(), (text or "").strip())

    def words(self, node):
        return [self.en(x) for x in (node.inner or [node.label]) if x]

    def nodes(self):
        return self.tv.nodes()

    def has(self, name, nodes=None):
        return next((n for n in (nodes or self.nodes()) if self.en(n.label) == name), None)

    def focus(self, nodes=None):
        return self.tv.focused(nodes or self.nodes())

    def screen(self, nodes=None):
        return [self.en(n.label) for n in (nodes or self.nodes()) if n.label]

    def key(self, name, times=1, pause=0.6):
        e2e.check(name != "DPAD_CENTER", "OK only through ok_*")
        for _ in range(times):
            self.tv.key(name, pause=pause)

    def _ok(self):
        self.tv.ok_open = True
        try:
            self.tv.key("DPAD_CENTER", pause=self.ok_pause)
        finally:
            self.tv.ok_open = False

    def in_menu(self, node):
        """In the side bar (left or right) or the top bar, and carries a menu name.
        A container holds several names of the bar and is no entry: it never takes the focus. An entry holds one."""
        if sum(1 for w in self.words(node) if w in MENU) != 1:
            return False
        l, u, r, d = node.box
        edge = r <= self.size[0] * 0.22 or l >= self.size[0] * 0.78 or d <= self.size[1] * 0.15
        return edge and any(w in MENU for w in self.words(node))

    def safe(self, node):
        return node is not None and not any(DANGER.search(w) for w in self.words(node))

    def ok_menu(self, name):
        f = self.focus()
        if not (f and self.in_menu(f) and name in self.words(f)):
            raise NotHere("the menu entry %r is not focused" % name)
        self._ok()

    def ok_button(self, name):
        """A button with exactly this label; only names that play or show something."""
        f = self.focus()
        if name not in ("Play", "TV guide", "More info") or not f or self.words(f)[:1] != [name]:
            raise NotHere("the button %r is not focused" % name)
        self._ok()

    def no_card(self, nodes, live=False):
        """Why the focused element must not be confirmed as a channel, title, category or cast member; "" when it may."""
        f, screen = self.focus(nodes), self.screen(nodes)
        if not f or self.in_menu(f) or f.box[1] < self.size[1] * 0.15 or not self.words(f):
            return "no channel or title is focused"
        if any(re.search(r"\bPIN\b", x) for x in screen) or all(len(x) == 1 or x.isdigit() for x in self.words(f)):
            return "a PIN page is on screen; nothing is entered there"
        if not self.safe(f) or any(PLAYS.search(x) for x in self.words(f)):
            return "a button is focused, not a channel or title"
        if not live and any(x in RESUMES for x in screen):
            return "OK could resume a started movie here"
        return ""

    def ok_card(self, live=False):
        """A channel, title, category or cast member: in the content (not the menu, not the bar at the top), with a
        text, without any word of DANGER, and nowhere where OK would start or resume a movie. [live]: the Live TV page."""
        why = self.no_card(self.nodes(), live)
        if why:
            raise NotHere(why)
        # After 3 s without a key a running trailer takes OK for itself ("Watch now"). A key without a function ends that.
        self.tv.key("SHIFT_LEFT", pause=0.1)
        self._ok()

    def down_to_card(self, live=False, presses=10):
        """Down until the focus is on something [ok_card] accepts."""
        for _ in range(presses):
            why = self.no_card(self.nodes(), live)
            if not why:
                return
            self.key("DPAD_DOWN")
        raise NotHere(why)

    def ok_letter(self, letter):
        """A key of the app's own keyboard on the search page."""
        f = self.focus()
        if not f or len(letter) != 1 or not letter.isalpha() or f.inner != [letter]:
            raise NotHere("the key %r is not focused" % letter)
        self._ok()

    def move_to(self, match, presses=30, hint="DPAD_DOWN"):
        """Moves the focus with the arrow keys to the first node [match] accepts. True when it is there."""
        seen, turn = set(), False
        for _ in range(presses):
            nodes = self.nodes()
            f = self.focus(nodes)
            if f and match(f):
                return True
            t = next((n for n in nodes if match(n)), None)
            if not t or not f:
                self.key(hint)
                continue
            x, y = t.center
            vertical = "DPAD_DOWN" if y > f.box[3] else "DPAD_UP" if y < f.box[1] else None
            horizontal = "DPAD_RIGHT" if x > f.box[2] else "DPAD_LEFT" if x < f.box[0] else None
            # A spot visited before: the focus swings between two places (down into the content, up again). Then the
            # other axis is tried. Comparing only with the last spot missed this swing and walked on the same keys.
            if f.box in seen:
                turn = not turn
            seen.add(f.box)
            self.key(((horizontal or vertical) if turn else (vertical or horizontal)) or "DPAD_RIGHT")
        return False

    def menu(self, name):
        """Opens the menu entry [name]."""
        entry = lambda n: self.in_menu(n) and name in self.words(n)
        if not any(self.in_menu(n) for n in self.nodes()):
            self.back_to_menu()
        f = self.focus()
        if not (f and self.in_menu(f)):
            self.key("DPAD_LEFT", 6, 0.3)
            f = self.focus()
            if not (f and self.in_menu(f)):
                # From the top bar, Left does not reach the side bar: go down into the content first
                self.key("DPAD_DOWN")
                self.key("DPAD_LEFT", 6, 0.3)
        if not self.move_to(entry, 30) and not self.move_to(entry, 30, "DPAD_UP"):
            raise NotHere("no menu entry %r" % name)
        self.ok_menu(name)
        self.settle()

    def settle(self, seconds=45):
        """Waits until nothing says "Loading"."""
        time.sleep(2)
        end = time.time() + seconds * self.tv.slow
        while True:
            words = self.screen()
            if not any(LOADING.search(w) for w in words):
                return
            e2e.check(time.time() < end, "still loading after %d s" % seconds)
            time.sleep(2)

    def back_to_menu(self):
        """Back (never OK) until the menu is on screen; starts the app again if Back left it."""
        for _ in range(6):
            if self.tv.front() not in (self.tv.pkg, ""):
                self.tv.launch()
                time.sleep(4)
            nodes = self.nodes()
            if self.has("Who's watching?", nodes):
                raise NotHere("the profile picker is on screen; nothing is entered there")
            if any(self.in_menu(n) for n in nodes):
                return
            self.key("BACK", pause=1.5)
        raise e2e.Fail("no way back to the menu with the Back key")

    def alive(self):
        """The app is in front and the cursor is somewhere."""
        e2e.check(self.tv.front() in (self.tv.pkg, ""), "the app is not in front any more")
        self.key("DPAD_DOWN")
        if not self.focus():
            self.key("DPAD_UP")
            e2e.check(self.focus() is not None, "no element has the focus")

    def into_content(self):
        for _ in range(4):
            f = self.focus()
            if f and not self.in_menu(f):
                return f
            self.key("DPAD_RIGHT")
        raise NotHere("the focus does not leave the menu")


# ---- the steps of set A ----

def home_rows(w):
    w.menu("Home")
    for key, times in (("DPAD_DOWN", 8), ("DPAD_RIGHT", 6), ("DPAD_UP", 8)):
        w.key(key, times)
        e2e.check(w.focus() is not None, "no element has the focus after %s" % key)
    w.alive()


def page(name):
    def f(w):
        w.menu(name)
        w.alive()
        w.key("DPAD_DOWN", 4)
        w.key("DPAD_RIGHT", 3)
        w.alive()
    return f


def start_channel(w):
    """Opens Live TV and confirms list entries until something plays."""
    w.menu("Live TV")
    if w.has("This list is still empty"):
        # The list your app has selected holds no channel. The test does not select another list: that would change
        # the app's own state. Add channels to the selected list in your app, or pick a list with channels by hand.
        raise NotHere("the list selected in your app is empty; the test does not change the list selection")
    w.into_content()
    w.down_to_card(live=True)
    for _ in range(4):
        w.ok_card(live=True)
        if w.tv.plays(20):
            return
        w.key("DPAD_RIGHT")
    raise NotHere("no channel started from the Live TV page")


def zapping(w):
    start_channel(w)
    for _ in range(5):
        w.key("CHANNEL_UP", pause=3)
    e2e.check(w.tv.plays(30), "the fifth channel does not play")


def pause(w):
    start_channel(w)
    w.key("MEDIA_PLAY_PAUSE", pause=3)
    w.key("MEDIA_PLAY_PAUSE", pause=2)
    e2e.check(w.tv.plays(25), "the channel does not go on after pause")


def rewind_after_zap(w):
    start_channel(w)
    w.key("CHANNEL_UP", pause=1)
    w.key("MEDIA_REWIND", pause=4)
    e2e.check(w.tv.front() in (w.tv.pkg, ""), "the app is not in front any more")
    e2e.check(w.tv.plays(30), "nothing plays after rewind right after a channel change")


def home_while_live(w):
    start_channel(w)
    w.key("HOME", pause=5)
    w.tv.launch()
    time.sleep(5)
    e2e.check(w.tv.front() in (w.tv.pkg, ""), "the app does not come back")
    w.alive()


def library(name):
    def f(w):
        note = ""
        w.menu(name)
        w.into_content()
        w.key("DPAD_LEFT")
        here = w.focus()
        if here and not w.in_menu(here):   # the category list: two further down, confirm
            w.key("DPAD_DOWN", 2)
            try:
                w.ok_card()
                w.settle()
                w.key("DPAD_RIGHT")
            except NotHere as e:
                note = "category not changed: %s" % e
        w.key("DPAD_DOWN", 10)
        w.key("DPAD_RIGHT", 5)
        w.alive()
        return note
    return f


def open_title(w):
    """A movie's page: has Play, Resume or Play again."""
    w.menu("Movies")
    w.into_content()
    w.down_to_card()
    for _ in range(4):
        w.ok_card()
        if w.tv.sounding():   # so soon after OK this is the player, not a trailer on the page: leave at once
            w.key("BACK", 2, 0.5)
            raise NotHere("something plays instead of a movie page; left at once")
        w.settle(15)
        screen = w.screen()
        if "Pause" not in screen and any(x in ("Play", "Resume", "Play again") for x in screen):
            return
        if w.tv.sounding():
            w.key("BACK", 2, 0.5)
            raise NotHere("something plays instead of a movie page; left at once")
        w.key("DPAD_RIGHT")
    raise NotHere("no movie page was opened")


def detail_and_person(w):
    open_title(w)
    for _ in range(12):
        nodes = w.nodes()
        head, f = w.has("Cast", nodes), w.focus(nodes)
        if head and f and f.box[1] >= head.box[1]:
            w.ok_card()
            w.settle()
            w.alive()
            w.key("BACK", pause=1.5)
            return "movie page and person page"
        w.key("DPAD_DOWN")
    w.alive()
    return "movie page; no cast row, person page not opened"


def movie(w):
    open_title(w)
    if not w.move_to(lambda n: w.words(n)[:1] == ["Play"], 8, "DPAD_UP"):
        raise NotHere("the movie has no plain Play button (a started one would move its saved place)")
    w.ok_button("Play")
    t0 = time.time()
    plays = w.tv.plays(MOVIE_SECONDS)
    while time.time() - t0 < MOVIE_SECONDS:
        time.sleep(1)
    w.key("BACK", pause=0.5)
    w.key("BACK", pause=1)
    e2e.check(plays, "the movie does not start within %d s" % MOVIE_SECONDS)


def search(w):
    w.menu("Search")
    w.into_content()
    for letter in "an":
        if not w.move_to(lambda n: n.inner == [letter] or n.inner == [letter.upper()], 20):
            raise NotHere("the search keyboard was not reached")
        f = w.focus()
        w.ok_letter(f.inner[0])
    w.settle()
    w.alive()


def settings(w):
    """Only moves over the settings; nothing is confirmed there."""
    w.menu("Settings")
    w.into_content()   # after this only up and down: left or right could move a slider
    w.key("DPAD_DOWN", 10)
    w.alive()
    w.key("DPAD_UP", 10)
    w.alive()


STEPS = [("A01", "Home rows", home_rows), ("A02", "Live TV page", page("Live TV")), ("A03", "Five channel changes", zapping),
         ("A04", "Pause live and go on", pause), ("A05", "Rewind right after a channel change", rewind_after_zap),
         ("A06", "Home while live, and back", home_while_live), ("A07", "Movies: category and scrolling", library("Movies")),
         ("A08", "Series: category and scrolling", library("Series")), ("A09", "Movie page and person page", detail_and_person),
         ("A10", "A movie starts", movie), ("A11", "Search", search), ("A12", "Settings (looked at only)", settings)]
STEPS += [("A%02d" % (13 + i), "Page: " + name, page(name)) for i, name in enumerate(PAGES)]


def crash_log(tv):
    """The crash or ANR of the app of [tv] since the last clear, redacted, or ""."""
    lines = tv.adb("logcat", "-d", "-b", "crash", "-v", "time", timeout=60).splitlines()
    at = next((i for i, l in enumerate(lines) if re.search(r"Process: %s\b(?!\.)" % re.escape(tv.pkg), l)), None)
    if at is not None:
        return redact("\n".join(lines[max(0, at - 3):at + 40]))
    lines = tv.adb("logcat", "-d", "-b", "system", "-v", "time", timeout=60).splitlines()
    at = next((i for i, l in enumerate(lines) if re.search(r"ANR in %s\b(?!\.)" % re.escape(tv.pkg), l)), None)
    return redact("\n".join(lines[at:at + 20])) if at is not None else ""


def walk(w, done, out, tag, say, save, only=None, deadline=None):
    """Runs the steps of set A on the app of [w]; [done] gets one entry per step."""
    for ident, title, f in STEPS:
        if ident in done or (only and ident not in only) or (deadline and time.time() > deadline):
            continue
        tv = w.tv
        tv.deadline, tv.system_dialogs = None, []
        t0, result, why = time.time(), "PASS", ""
        try:
            tv.adb("logcat", "-c")
            tv.limit(420)
            w.back_to_menu()
            why = f(w) or ""
        except NotHere as e:
            result, why = "N/A", str(e)
        except (e2e.Fail, OSError) as e:
            result, why = "FAIL", str(e)
        except Forbidden as e:
            result, why = "SKIP", "error in the test script: %s" % e
        tv.deadline = None
        log = crash_log(tv)
        if log or tv.system_dialogs:
            result, why = "FAIL", "crash or ANR. " + why
        shot = ""
        try:   # a picture of every step: the pages are judged by eye as well
            tv.shot("%s-%s" % (tag, ident))
            shot = "%s-%s.png" % (tag, ident)
        except (e2e.Fail, OSError):
            pass
        done[ident] = {"title": title, "result": result, "why": redact(why), "log": log, "shot": shot, "seconds": round(time.time() - t0)}
        save()
        say("%-5s %s %4.0f s  %s%s" % (result, ident, time.time() - t0, title, "  -- " + redact(why)[:150] if why else ""))


# ---- speed ----

def cold_start(tv):
    """One start from nothing: milliseconds until the first screen, or None."""
    tv.stop()
    time.sleep(3)
    tv.adb("logcat", "-c")
    out = tv.sh("am start -W -n %s/com.ipvio.stream.MainActivity" % tv.pkg, timeout=90)
    time.sleep(6)
    m = re.search(r"TotalTime: (\d+)", out)
    if m:
        return int(m.group(1))
    d = re.search(r"Displayed %s/[^:]+: \+(?:(\d+)s)?(\d+)ms" % re.escape(tv.pkg), tv.adb("logcat", "-d", "-b", "system"))
    return int(d.group(1) or 0) * 1000 + int(d.group(2)) if d else None


def scrolling(w):
    """Frames and memory while Home is scrolled."""
    tv = w.tv
    w.menu("Home")
    time.sleep(5)
    tv.sh("dumpsys gfxinfo %s reset" % tv.pkg)
    for key, times in (("DPAD_DOWN", 8), ("DPAD_RIGHT", 10), ("DPAD_LEFT", 10), ("DPAD_UP", 8)):
        w.key(key, times, 0.4)
    got = {}
    g = tv.sh("dumpsys gfxinfo " + tv.pkg)
    for key, rx in (("frames_total", r"Total frames rendered: (\d+)"), ("frames_janky", r"Janky frames: \d+ \(([\d.]+)%"),
                    ("frames_p90", r"90th percentile: (\d+)ms")):
        m = re.search(rx, g)
        if m:
            got[key] = float(m.group(1))
    m = re.search(r"TOTAL(?: PSS:)?\s+(\d+)", tv.sh("dumpsys meminfo " + tv.pkg))
    if m:
        got["pss_mb"] = round(int(m.group(1)) / 1024)
    return got
