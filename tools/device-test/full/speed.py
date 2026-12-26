"""Part s of full_test.py: the speed test. Installed app and test app in turns, both with the same playlist.

Every number is stored as data[metric][app] = list of values. The installed app is only looked at, moved in and played
(safeset.py). Channel opening and the playlist import can only be measured in the test app.
A time taken from outside (OK until sound) is coarse: the screen key and the question to the stick take about a second.
"""
import re, subprocess, time

import tv_e2e as e2e
import safeset

ROUNDS = 3
OPENS = 20
SCREENS = ("Home", "Live TV", "Movies", "Series")
NAMES = {"normal": "installed", "test": "test"}


def add(data, metric, app, value):
    if value is not None:
        data.setdefault(metric, {}).setdefault(app, []).append(value)


def parse_frames(text):
    got = {}
    for key, rx in (("janky frames %", r"Janky frames: \d+ \(([\d.]+)%"), ("frame time p90 ms", r"90th percentile: (\d+)ms")):
        m = re.search(rx, text)
        if m:
            got[key] = float(m.group(1))
    return got


def open_total(log):
    """Milliseconds of the app's own "channel-open ... total=" line (test builds), or None."""
    m = re.search(r"channel-open from=\S+.*?\btotal=(\d+)", log)
    return int(m.group(1)) if m else None


def scroll(w, page):
    """Frames and memory while [page] is moved through: down and up, right and left."""
    w.menu(page)
    time.sleep(5)
    if page == "Live TV":
        w.into_content()
    w.tv.sh("dumpsys gfxinfo %s reset" % w.tv.pkg)
    for key, times in (("DPAD_DOWN", 8), ("DPAD_RIGHT", 6), ("DPAD_LEFT", 5), ("DPAD_UP", 8)):
        w.key(key, times, 0.4)
    got = parse_frames(w.tv.sh("dumpsys gfxinfo " + w.tv.pkg))
    m = re.search(r"TOTAL(?: PSS:)?\s+(\d+)", w.tv.sh("dumpsys meminfo " + w.tv.pkg))
    if m:
        got["memory MB"] = round(int(m.group(1)) / 1024)
    return got


def until_sound(tv, seconds=40):
    t0 = time.time()
    while time.time() - t0 < seconds:
        if tv.sounding():
            return round(time.time() - t0, 1)
    return None


def confirm_and_time(w, confirm):
    """Seconds from the OK of [confirm] until sound, or None; nothing may play before."""
    if w.tv.sounding():
        raise safeset.NotHere("something plays already (preview): not measured")
    w.ok_pause = 0
    try:
        confirm()
    finally:
        w.ok_pause = 1.5
    return until_sound(w.tv)


def live_start(w):
    w.menu("Live TV")
    w.into_content()
    w.down_to_card(live=True)
    seconds = confirm_and_time(w, lambda: w.ok_card(live=True))
    w.key("BACK", pause=1)
    return seconds


def movie_start(w):
    safeset.open_title(w)
    if not w.move_to(lambda n: w.words(n)[:1] == ["Play"], 8, "DPAD_UP"):
        raise safeset.NotHere("the movie has no plain Play button")
    seconds = confirm_and_time(w, lambda: w.ok_button("Play"))
    w.key("BACK", pause=0.5)   # stopped at once: a place is kept from 30 s on
    w.key("BACK", pause=1)
    return seconds


def measure(data, notes, what, app, f):
    """One measurement; a page that cannot be reached is a note, never the end of the test."""
    try:
        return f()
    except e2e.DeviceGone:
        raise
    except (e2e.Fail, safeset.NotHere, safeset.Forbidden, subprocess.TimeoutExpired, OSError) as e:
        text = "%s (%s app): %s" % (what, NAMES[app], safeset.redact(str(e))[:120])
        if text not in notes:
            notes.append(text)
        return None


def run(ctx, walkers, data, notes, save, say, crash_log):
    """[walkers]: [(app, Walk)], the installed app first when it is there."""
    crashes = data.setdefault("crashes", {})
    for round_ in range(1, ROUNDS + 1):
        for app, w in walkers:
            say("Speed round %d of %d, %s app" % (round_, ROUNDS, NAMES[app]))
            w.tv.adb("logcat", "-c")
            for _ in range(2):
                add(data, "cold start ms", app, measure(data, notes, "cold start", app, lambda: safeset.cold_start(w.tv)))
            steps = [("scroll " + page, lambda page=page: scroll(w, page)) for page in SCREENS]
            steps += [("live channel: OK to sound s", lambda: live_start(w)), ("movie: OK to sound s", lambda: movie_start(w))]
            for what, f in steps:
                w.tv.deadline, w.tv.system_dialogs = None, []
                w.tv.limit(300)

                def fresh(f=f):
                    w.tv.stop()
                    w.tv.launch()
                    time.sleep(10 * w.tv.slow)
                    w.back_to_menu()
                    return f()

                got = measure(data, notes, what, app, fresh)
                if isinstance(got, dict):
                    for key, value in got.items():
                        add(data, "%s: %s" % (what, key), app, value)
                else:
                    add(data, what, app, got)
                w.tv.deadline = None
                if measure(data, notes, "crash log", app, lambda: crash_log(w)):
                    crashes[app] = crashes.get(app, 0) + 1
                    notes.append("CRASH or ANR in the %s app during: %s" % (NAMES[app], what))
                    w.tv.adb("logcat", "-c")
                save()
            w.tv.stop()
    channel_opens(ctx, data, notes, save, say)


def channel_opens(ctx, data, notes, save, say):
    """Test app only: the app's own timing of [OPENS] channel openings."""
    tv = ctx.tv
    say("Speed: opening %d channels in the test app" % OPENS)
    tv.deadline = None
    tv.stop()
    tv.launch()
    time.sleep(20)
    missing = 0
    for n in range(20, 20 + OPENS):
        tv.adb("logcat", "-c")
        tv.sh("am start -n %s --activity-single-top --ei autotest_open %d" % (e2e.ACTIVITY, n))
        total, end = None, time.time() + 25
        while total is None and time.time() < end:
            time.sleep(1)
            total = open_total(tv.adb("logcat", "-d", "-s", "StartPerf:D"))
        add(data, "channel open ms (app's own timing)", "test", total)
        missing += total is None
        tv.key("BACK", pause=3)
        save()
    if missing:
        notes.append("%d of %d channels gave no time (dead channel or no picture within 25 s)" % (missing, OPENS))
    tv.stop()
