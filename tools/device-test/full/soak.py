"""Part c of full_test.py: hours of use of the TEST app with your playlist, until the time is up.

Crashes, "app isn't responding", steps that stop working and memory that keeps growing only show after a long time.
Live steps run in one app process for a while (so that memory can be compared), then steps that start the app fresh.
Never on the installed app. No test provider: what plays comes from your provider, with one stream at a time.
"""
import random, re, subprocess, time, traceback

import tv_e2e as e2e
import safeset

check = e2e.check
HOME_KEY, PAUSE_KEY, REWIND_KEY = "KEYCODE_HOME", "KEYCODE_MEDIA_PAUSE", "KEYCODE_MEDIA_REWIND"
STEP_SECONDS = 420     # limit of one step
LIVE_BLOCK = 20 * 60   # seconds of live steps in one app process
MAX_SHOTS = 12         # pictures kept in the report
GIVE_UP = 8            # failures in a row: set up again; twice without a pass between: stop


def watch(r):
    """Just watching, as in the evening."""
    time.sleep(120)
    check(r.tv.plays(30), "the channel stopped playing")


def zap(r):
    for key in ("CHANNEL_UP",) * 4 + ("CHANNEL_DOWN",) * 2:
        r.tv.key(key, pause=8)
    check(r.tv.plays(45), "nothing plays after changing channels")


def rewind(r):
    r.tv.key("CHANNEL_UP", pause=2)
    r.tv.key(REWIND_KEY, REWIND_KEY, pause=0.3)
    time.sleep(8)
    check(r.tv.plays(45), "nothing plays after rewinding")


def pause(r):
    r.tv.key(PAUSE_KEY, pause=45)
    if r.tv.sounding():
        return "the pause key did not pause on this device"
    r.tv.key(PAUSE_KEY, pause=3)
    check(r.tv.plays(45), "the channel does not go on after a pause")


def home_back(r):
    r.tv.key(HOME_KEY, pause=30)
    r.tv.launch()
    check(r.tv.plays(45), "no picture after Home and back")


def browse(run_step):
    """A step of set A (safeset.py) on a freshly started app."""
    def f(r):
        r.tv.home()
        r.walk.tv.deadline = r.tv.deadline
        try:
            r.walk.back_to_menu()
            return run_step(r.walk)
        finally:
            r.walk.tv.deadline = None
    return f


def home_scroll(r):
    r.tv.home()
    for key, times in (("DPAD_DOWN", 10), ("DPAD_RIGHT", 8), ("DPAD_UP", 10)):
        for _ in range(times):
            r.tv.key(key, pause=0.6)
    check(r.tv.front() == e2e.PKG, "the app is not in front")


def sports(r):
    """The Sports Hub, opened through the test build's own entry (as t322-sport-perf.ps1 does)."""
    r.tv.home()
    r.tv.sh("am start -n %s --activity-single-top --ez autotest_sport true" % e2e.ACTIVITY)
    time.sleep(20)
    for key, times in (("DPAD_DOWN", 8), ("DPAD_RIGHT", 6), ("DPAD_UP", 8)):
        for _ in range(times):
            r.tv.key(key, pause=0.8)
    check(r.tv.front() == e2e.PKG, "the app is not in front")


def cold_starts(r):
    for _ in range(5):
        r.tv.home()


LIVE = (("watch", "Watch a channel for 2 minutes", watch), ("zap", "Change channels", zap),
        ("rewind", "Rewind right after a channel change", rewind), ("pause", "Pause for 45 s and go on", pause),
        ("home", "Home for 30 s and back", home_back))
FRESH = (("homescroll", "Home: scrolling the rows", home_scroll), ("sports", "Sports Hub", sports),
         ("movies", "Movies: a category and scrolling", browse(safeset.library("Movies"))),
         ("series", "Series: a category and scrolling", browse(safeset.library("Series"))),
         ("movie", "A movie starts", browse(safeset.movie)), ("search", "Search", browse(safeset.search)),
         ("starts", "Five starts in a row", cold_starts))


def open_channel(tv, number):
    """The n-th live channel, opened by the test build itself (as t342b-channel-open.ps1 does): no menu walk, and it
    does not depend on the list that is selected. The installed app has no such way."""
    tv.sh("am start -n %s --activity-single-top --ei autotest_open %d" % (e2e.ACTIVITY, number))


def memory(tv):
    m = re.search(r"TOTAL(?: PSS:)?\s+(\d+)", tv.sh("dumpsys meminfo " + e2e.PKG))
    return round(int(m.group(1)) / 1024) if m else None


def run(ctx, walk, playlist, data, out, save, say, deadline, crash_log):
    """[walk] moves through the test app; [data] is results["soak"]; [crash_log] gives the log of a crash, or ""."""
    tv, rng = ctx.tv, random.Random(data.setdefault("seed", int(time.time())))
    ctx.walk = walk
    data.setdefault("steps", {})
    data.setdefault("failures", [])
    data.setdefault("live", [])      # one list of MB per app process of live steps
    data.setdefault("seconds", 0)

    def set_up():
        tv.deadline = None
        tv.stop()
        ctx.dev.install(ctx.apk("debug"))
        tv.limit(1800)
        ctx.form = {"url": playlist}
        try:
            ctx.setup("xtream")
        finally:
            ctx.form = None
        ctx.dev.set_prefs("ipvio_livetv", ts=True)   # "Rewind live TV" on, for the rewind step
        tv.deadline = None

    def step(ident, title, f):
        row = data["steps"].setdefault(ident, {"title": title, "done": 0, "failed": 0})
        tv.deadline, tv.system_dialogs, why, note = None, [], "", ""
        t0 = time.time()
        try:
            tv.limit(STEP_SECONDS)
            ctx.dev.volume("--set 0")     # the TV stays silent, also after a restart of the stick
            tv.adb("logcat", "-c")
            note = f(ctx) or ""
            check(tv.front() == e2e.PKG, "the app is not in front")
        except e2e.DeviceGone:
            raise
        except safeset.NotHere as e:   # your playlist may have no movies or series
            note = "not available: %s" % safeset.redact(str(e))
        except (e2e.Fail, e2e.Skip, e2e.Missing, safeset.Forbidden, subprocess.TimeoutExpired, OSError) as e:
            why = str(e) or type(e).__name__
        except Exception as e:   # a mistake in the test itself must not end the night
            traceback.print_exc()
            why = "error in the test script: %r" % e
        tv.deadline = None
        try:
            log = crash_log(tv)
        except e2e.Fail:
            log = ""
        if log or tv.system_dialogs:
            why = ("crash or ANR. " + why).strip()
        row["done"] += 1
        data["seconds"] += round(time.time() - t0)
        if why:
            row["failed"] += 1
            fail = {"step": ident, "title": title, "why": safeset.redact(why), "at": time.strftime("%H:%M"),
                    "log": safeset.redact(log), "shot": ""}
            if sum(bool(x["shot"]) for x in data["failures"]) < MAX_SHOTS:
                fail["shot"] = "C-%03d.png" % len(data["failures"])
                try:
                    tv.shot(fail["shot"][:-4])
                except e2e.Fail:
                    fail["shot"] = ""
            data["failures"].append(fail)
            say("FAIL soak %-8s %s" % (ident, why[:140]))
        elif note:
            row["note"] = note
        save()
        return not why

    def start_live():
        tv.home()
        for _ in range(4):   # a single channel of a provider can be dead
            open_channel(tv, rng.randint(1, 200))
            if tv.plays(30):
                return
        raise e2e.Fail("none of four channels plays")

    say("Part c: long run on the test app until %s" % time.strftime("%H:%M", time.localtime(deadline)))
    set_up()
    bad, setups, last_said = 0, 0, time.time()
    while time.time() < deadline:
        if bad >= GIVE_UP:
            setups += 1
            if setups > 1:
                data["stopped"] = "%d steps in a row failed twice; the long run was stopped early." % GIVE_UP
                break
            say("Many failures in a row: setting the test app up again")
            set_up()
            bad = 0
        series, data_start = [], time.time()
        ok = step("live", "Start the app and play a channel", lambda r: start_live())
        bad = 0 if ok else bad + 1
        if ok:
            data["live"].append(series)
            todo = []
            while time.time() < min(deadline, data_start + LIVE_BLOCK):
                if not todo:
                    todo = rng.sample(LIVE, len(LIVE))
                ok = step(*todo.pop())
                bad, setups = (0, 0) if ok else (bad + 1, setups)
                if not ok:
                    break      # a fresh process for the next step
                try:
                    mb = memory(tv)
                except e2e.Fail:
                    mb = None
                if mb:
                    series.append(mb)
                    save()
                if time.time() - last_said > 900:
                    last_said = time.time()
                    done = sum(x["done"] for x in data["steps"].values())
                    say("Long run: %d steps, %d failed, memory %s MB" % (done, len(data["failures"]), series[-1] if series else "?"))
        for ident, title, f in rng.sample(FRESH, len(FRESH)):
            if time.time() >= deadline:
                break
            if not step(ident, title, f):
                bad += 1
            elif ident == "movie":   # browsing and starting work even when nothing plays
                bad = 0
    tv.deadline = None
    tv.stop()
    save()


def growth(series):
    """MB more at the end of a live block than at its start (medians of three), or None when it is too short."""
    if len(series) < 6:
        return None
    mid = lambda v: sorted(v)[len(v) // 2]
    return mid(series[-3:]) - mid(series[:3])
